package com.team4.sogogi.order.service;

import com.team4.sogogi.global.common.PageResponse;
import com.team4.sogogi.global.exception.BusinessException;
import com.team4.sogogi.global.exception.ErrorCode;
import com.team4.sogogi.order.domain.DeliveryPolicy;
import com.team4.sogogi.order.domain.Order;
import com.team4.sogogi.order.domain.OrderStatus;
import com.team4.sogogi.order.dto.AdminOrderSearchCondition;
import com.team4.sogogi.order.dto.OrderCreateRequest;
import com.team4.sogogi.order.dto.OrderItemRequest;
import com.team4.sogogi.order.dto.OrderResponse;
import com.team4.sogogi.order.dto.OrderUpdateRequest;
import com.team4.sogogi.order.event.OrderChangedEvent;
import com.team4.sogogi.order.repository.OrderRepository;
import com.team4.sogogi.product.domain.Product;
import com.team4.sogogi.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.team4.sogogi.order.repository.OrderSpecifications.containsProduct;
import static com.team4.sogogi.order.repository.OrderSpecifications.deliveredOn;
import static com.team4.sogogi.order.repository.OrderSpecifications.hasStatus;
import static com.team4.sogogi.order.repository.OrderSpecifications.orderedFrom;
import static com.team4.sogogi.order.repository.OrderSpecifications.orderedUntil;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    // 관리자 주문 목록에서 정렬 기준으로 쓸 수 있는 속성
    private static final Set<String> SORTABLE_PROPERTIES = new LinkedHashSet<>(List.of("id", "createdAt", "deliveryDate"));

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final DeliveryPolicy deliveryPolicy;
    private final ApplicationEventPublisher eventPublisher;

    public List<OrderResponse> findByEmail(String email) {
        return orderRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc(email).stream()
                .map(OrderResponse::from)
                .toList();
    }

    /**
     * 관리자: 주문 검색 + 페이징. 비어 있는 조건은 빠지고, 모두 비면 전체 주문을 조회한다.
     * 1) 조건·페이지로 주문만 조회(목록 + 전체 개수)  2) 그 페이지의 주문을 항목·상품과 함께 한 번에 조회 (N+1 방지)
     */
    public PageResponse<OrderResponse> search(AdminOrderSearchCondition condition, Pageable pageable) {
        validate(condition, pageable);

        // 값이 없는 조건은 unrestricted()라서 빠진다. 모두 비면 전체 조회.
        Specification<Order> spec = Specification.allOf(
                deliveredOn(condition.deliveryDate()),
                hasStatus(condition.status()),
                orderedFrom(condition.startDate()),
                orderedUntil(condition.endDate()),
                containsProduct(condition.productName())
        );

        Page<Order> page = orderRepository.findAll(spec, pageable);
        if (page.isEmpty()) {
            return PageResponse.from(page.map(OrderResponse::from));
        }

        List<Long> ids = page.getContent().stream().map(Order::getId).toList();
        Map<Long, Order> withItems = orderRepository.findWithItemsByIdIn(ids).stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));

        // 2번 조회는 순서를 보장하지 않으므로 1번 조회(정렬된 페이지)의 순서대로 응답을 만든다.
        return PageResponse.from(page.map(order -> OrderResponse.from(withItems.get(order.getId()))));
    }

    private static void validate(AdminOrderSearchCondition condition, Pageable pageable) {
        if (condition.startDate() != null && condition.endDate() != null
                && condition.startDate().isAfter(condition.endDate())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "주문일 시작이 끝보다 늦을 수 없습니다.");
        }
        // 없는 속성으로 정렬하면 500이 나므로 허용한 항목만 받는다. (입력값은 메시지에 넣지 않는다)
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_PROPERTIES.contains(order.getProperty())) {
                throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE,
                        "sort: 정렬할 수 있는 항목은 " + SORTABLE_PROPERTIES + " 입니다.");
            }
        }
    }

    /** 관리자: 주문 배송 상태 변경 (ORDERED → SHIPPED). 변경 감지로 저장된다. */
    @Transactional
    public OrderResponse changeStatus(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND, "id=" + orderId));
        order.changeStatus(status);
        return OrderResponse.from(order);
    }

    /**
     * 같은 이메일 + 같은 배송일 + ORDERED 주문이 있으면 그 주문에 합치고(같은 상품은 수량 합산),
     * 없으면 새 주문을 만든다. 취소·배송된 주문에는 합치지 않는다.
     */
    @Transactional
    public OrderResponse create(OrderCreateRequest request) {
        LocalDate deliveryDate = deliveryPolicy.getDeliveryDateKorea();

        Optional<Order> existing = orderRepository
                .findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                        request.email(), deliveryDate, OrderStatus.ORDERED);
        // 기존 주문에 합치면 "수정", 새로 만들면 "새 주문"으로 알린다
        OrderChangedEvent.Type eventType = existing.isPresent()
                ? OrderChangedEvent.Type.UPDATED
                : OrderChangedEvent.Type.CREATED;

        Order order = existing
                .map(found -> {
                    // 현재 정책: 같은 이메일·다른 주소면 최신 주소로 갱신 (주소별로 분리는 추후 추가)
                    found.changeAddress(request.address(), request.postcode());
                    return found;
                })
                .orElseGet(() -> Order.builder()
                        .email(request.email())
                        .address(request.address())
                        .postcode(request.postcode())
                        .deliveryDate(deliveryDate)
                        .build());

        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND, "id=" + itemRequest.productId()));
            order.addItem(product, itemRequest.quantity());
        }

        Order saved = orderRepository.save(order);
        // 알림은 커밋 후 리스너(SlackOrderNotifier)가 비동기로 보낸다. 실패해도 주문에는 영향 없음
        eventPublisher.publishEvent(OrderChangedEvent.of(eventType, saved));
        return OrderResponse.from(saved);
    }

    /** 고객 주문 취소: 행을 지우지 않고 CANCELED로 바꾼다. 배송 전(ORDERED)만 가능. */
    @Transactional
    public OrderResponse cancel(Long id) {
        Order order = findOrder(id);
        order.cancel();
        eventPublisher.publishEvent(OrderChangedEvent.of(OrderChangedEvent.Type.CANCELED, order));
        return OrderResponse.from(order);
    }

    /** 고객 주문 수정: 배송지와 주문에 있는 상품의 수량을 바꾼다. 배송 전(ORDERED)만 가능. */
    @Transactional
    public OrderResponse update(Long id, OrderUpdateRequest request) {
        Order order = findOrder(id);
        order.update(request.address(), request.postcode());
        for (OrderItemRequest item : request.items()) {
            order.changeItemQuantity(item.productId(), item.quantity());
        }
        eventPublisher.publishEvent(OrderChangedEvent.of(OrderChangedEvent.Type.UPDATED, order));
        return OrderResponse.from(order);
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND, "id=" + id));
    }
}
