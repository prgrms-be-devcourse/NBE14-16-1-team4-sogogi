package com.team4.sogogi.order.domain;

import com.team4.sogogi.global.exception.BusinessException;
import com.team4.sogogi.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderStatusChangeTest {

    private Order newOrder(OrderStatus status) {
        Order order = Order.builder()
                .email("a@example.com").address("서울").postcode("06236")
                .deliveryDate(LocalDate.of(2026, 11, 27))
                .build();
        ReflectionTestUtils.setField(order, "status", status);
        return order;
    }

    @Test
    void ORDERED에서_SHIPPED로_바뀐다() {
        Order order = newOrder(OrderStatus.ORDERED);

        order.changeStatus(OrderStatus.SHIPPED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void 취소된_주문은_바꿀_수_없다() {
        Order order = newOrder(OrderStatus.CANCELED);

        assertThatThrownBy(() -> order.changeStatus(OrderStatus.SHIPPED))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ORDER_ALREADY_CANCELED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELED);
    }

    @Test
    void 이미_배송된_주문은_바꿀_수_없다() {
        Order order = newOrder(OrderStatus.SHIPPED);

        assertThatThrownBy(() -> order.changeStatus(OrderStatus.SHIPPED))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ORDER_ALREADY_SHIPPED);
    }

    @Test
    void ORDERED에서_SHIPPED_외의_상태로는_바꿀_수_없다() {
        Order order = newOrder(OrderStatus.ORDERED);

        assertThatThrownBy(() -> order.changeStatus(OrderStatus.CANCELED))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS_TRANSITION);
        assertThatThrownBy(() -> order.changeStatus(OrderStatus.ORDERED))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_ORDER_STATUS_TRANSITION);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ORDERED);
    }
}
