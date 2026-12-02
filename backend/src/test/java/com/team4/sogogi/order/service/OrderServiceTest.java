package com.team4.sogogi.order.service;

import com.team4.sogogi.global.exception.BusinessException;
import com.team4.sogogi.global.exception.ErrorCode;
import com.team4.sogogi.order.domain.DeliveryPolicy;
import com.team4.sogogi.order.domain.Order;
import com.team4.sogogi.order.domain.OrderStatus;
import com.team4.sogogi.order.dto.OrderCreateRequest;
import com.team4.sogogi.order.dto.OrderItemRequest;
import com.team4.sogogi.order.repository.OrderRepository;
import com.team4.sogogi.product.domain.Product;
import com.team4.sogogi.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import com.team4.sogogi.order.event.OrderChangedEvent;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 주문 병합 단위 테스트 (Mockito)
 * 스프링·DB 없이 Repository와 DeliveryPolicy를 가짜(Mock)로 넣어 OrderService.create만 검사한다.
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    OrderRepository orderRepository;

    @Mock
    ProductRepository productRepository;

    @Mock
    DeliveryPolicy deliveryPolicy;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    OrderService orderService;

    // 가짜 DeliveryPolicy가 돌려줄 배송일
    private final LocalDate deliveryDate = LocalDate.of(2026, 12, 1);

    private Product productA;
    private Product productB;

    @BeforeEach
    void setUp() {
        productA = Product.builder().name("A").category("커피콩").price(5000).description("설명").build();
        productB = Product.builder().name("B").category("커피콩").price(6000).description("설명").build();
        ReflectionTestUtils.setField(productA, "id", 1L);
        ReflectionTestUtils.setField(productB, "id", 2L);
        when(deliveryPolicy.getDeliveryDateKorea()).thenReturn(deliveryDate);
    }

    private OrderCreateRequest request(String address, String postcode, Long productId, int quantity) {
        return new OrderCreateRequest("a@test.com", address, postcode,
                List.of(new OrderItemRequest(productId, quantity)));
    }

    private Order existingOrder() {
        Order order = Order.builder()
                .email("a@test.com").address("서울").postcode("06236")
                .deliveryDate(deliveryDate)
                .build();
        order.addItem(productA, 1);
        return order;
    }

    /** 가짜 save: 받은 주문을 그대로 돌려준다 */
    private void saveReturnsArgument() {
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 합칠_주문이_있으면_기존_주문에_상품이_추가되고_새_주문은_만들지_않는다() {
        // given: 같은 이메일·배송일·ORDERED 주문이 이미 있다 (A 1개)
        Order existing = existingOrder();
        when(orderRepository.findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                anyString(), any(), any())).thenReturn(Optional.of(existing));
        when(productRepository.findById(2L)).thenReturn(Optional.of(productB));
        saveReturnsArgument();

        // when: B 2개를 주문한다
        orderService.create(request("서울", "06236", 2L, 2));

        // then: 저장된 건 기존 주문 객체 그대로이고, 줄이 2개(A, B)가 됐다
        ArgumentCaptor<Order> saved = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(saved.capture());
        assertThat(saved.getValue()).isSameAs(existing);
        assertThat(existing.getOrderItems()).hasSize(2);
    }

    @Test
    void 합칠_주문의_주소가_다르면_최신_주소로_바뀐다() {
        // given: 기존 주문 주소는 서울
        Order existing = existingOrder();
        when(orderRepository.findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                anyString(), any(), any())).thenReturn(Optional.of(existing));
        when(productRepository.findById(1L)).thenReturn(Optional.of(productA));
        saveReturnsArgument();

        // when: 부산 주소로 다시 주문한다
        orderService.create(request("부산", "48058", 1L, 1));

        // then: 기존 주문의 주소가 부산으로 바뀌었다
        assertThat(existing.getAddress()).isEqualTo("부산");
        assertThat(existing.getPostcode()).isEqualTo("48058");
    }

    @Test
    void 합칠_주문이_없으면_새_ORDERED_주문을_만든다() {
        // given: 합칠 주문이 없다
        when(orderRepository.findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                anyString(), any(), any())).thenReturn(Optional.empty());
        when(productRepository.findById(1L)).thenReturn(Optional.of(productA));
        saveReturnsArgument();

        // when
        orderService.create(request("서울", "06236", 1L, 3));

        // then: 새 주문이 저장됐고, 상태는 ORDERED, 배송일은 DeliveryPolicy가 준 날짜다
        ArgumentCaptor<Order> saved = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(saved.capture());
        Order order = saved.getValue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ORDERED);
        assertThat(order.getDeliveryDate()).isEqualTo(deliveryDate);
        assertThat(order.getOrderItems()).hasSize(1);
        assertThat(order.getOrderItems().get(0).getQuantity()).isEqualTo(3);
    }

    @Test
    void 합칠_주문은_이메일과_배송일과_ORDERED_상태로_찾는다() {
        // given
        when(orderRepository.findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                anyString(), any(), any())).thenReturn(Optional.empty());
        when(productRepository.findById(1L)).thenReturn(Optional.of(productA));
        saveReturnsArgument();

        // when
        orderService.create(request("서울", "06236", 1L, 1));

        // then: 조회할 때 넘긴 값이 맞는지 확인 (취소·배송된 주문에는 합치지 않음)
        verify(orderRepository).findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                eq("a@test.com"), eq(deliveryDate), eq(OrderStatus.ORDERED));
    }

    @Test
    void 주문이_저장되면_주문_완료_이벤트를_발행한다() {
        // given
        when(orderRepository.findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                anyString(), any(), any())).thenReturn(Optional.empty());
        when(productRepository.findById(1L)).thenReturn(Optional.of(productA));
        saveReturnsArgument();

        // when: A 2개 (5000원 × 2)
        orderService.create(request("서울", "06236", 1L, 2));

        // then: 이메일·금액·배송일이 담긴 이벤트가 나간다 (id는 가짜 저장이라 null)
        verify(eventPublisher).publishEvent(new OrderChangedEvent(OrderChangedEvent.Type.CREATED, null, "a@test.com", 10000, deliveryDate));
    }

    @Test
    void 기존_주문에_합쳐지면_새_주문이_아니라_수정_이벤트를_발행한다() {
        // given: 같은 이메일·배송일·ORDERED 주문이 이미 있다 (A 1개 = 5000원)
        Order existing = existingOrder();
        when(orderRepository.findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                anyString(), any(), any())).thenReturn(Optional.of(existing));
        when(productRepository.findById(1L)).thenReturn(Optional.of(productA));
        saveReturnsArgument();

        // when: A 2개를 더 주문한다 (합산 A 3개 = 15000원)
        orderService.create(request("서울", "06236", 1L, 2));

        // then: CREATED가 아니라 UPDATED 이벤트가 합산 금액으로 나간다
        verify(eventPublisher).publishEvent(new OrderChangedEvent(OrderChangedEvent.Type.UPDATED, null, "a@test.com", 15000, deliveryDate));
        verify(eventPublisher, never()).publishEvent(argThat((Object e) ->
                e instanceof OrderChangedEvent changed && changed.type() == OrderChangedEvent.Type.CREATED));
    }

    @Test
    void 없는_상품이면_PRODUCT_NOT_FOUND_예외가_난다() {
        // given: 99번 상품은 없다
        when(orderRepository.findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
                anyString(), any(), any())).thenReturn(Optional.empty());
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> orderService.create(request("서울", "06236", 99L, 1)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
    }
}
