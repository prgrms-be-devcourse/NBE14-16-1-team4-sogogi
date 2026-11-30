package com.team4.sogogi.order.service;

import com.team4.sogogi.global.exception.BusinessException;
import com.team4.sogogi.global.exception.ErrorCode;
import com.team4.sogogi.order.domain.DeliveryPolicy;
import com.team4.sogogi.order.domain.Order;
import com.team4.sogogi.order.domain.OrderStatus;
import com.team4.sogogi.order.dto.OrderCreateRequest;
import com.team4.sogogi.order.dto.OrderItemRequest;
import com.team4.sogogi.order.dto.OrderResponse;
import com.team4.sogogi.order.dto.OrderUpdateRequest;
import com.team4.sogogi.order.repository.OrderRepository;
import com.team4.sogogi.product.domain.Product;
import com.team4.sogogi.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final DeliveryPolicy deliveryPolicy;

    public List<OrderResponse> findByEmail(String email) {
        return orderRepository.findByEmailIgnoreCaseOrderByCreatedAtDesc(email).stream()
                .map(OrderResponse::from)
                .toList();
    }

    /** 관리자: 배송일(배송 그룹)별 주문 목록. 날짜가 없으면 지금 주문하면 들어갈 배송 그룹을 조회한다. */
    public List<OrderResponse> findByDeliveryDate(LocalDate deliveryDate) {
        LocalDate targetDate = (deliveryDate != null)
                ? deliveryDate
                : deliveryPolicy.getDeliveryDateKorea();

        return orderRepository.findByDeliveryDate(targetDate, Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(OrderResponse::from)
                .toList();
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

        Order order = orderRepository
                .findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                        request.email(), deliveryDate, OrderStatus.ORDERED)
                .map(existing -> {
                    // 현재 정책: 같은 이메일·다른 주소면 최신 주소로 갱신 (주소별로 분리는 추후 추가)
                    existing.changeAddress(request.address(), request.postcode());
                    return existing;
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

        return OrderResponse.from(orderRepository.save(order));
    }

    /** 고객 주문 취소: 행을 지우지 않고 CANCELED로 바꾼다. 배송 전(ORDERED)만 가능. */
    @Transactional
    public OrderResponse cancel(Long id) {
        Order order = findOrder(id);
        order.cancel();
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
        return OrderResponse.from(order);
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND, "id=" + id));
    }
}
