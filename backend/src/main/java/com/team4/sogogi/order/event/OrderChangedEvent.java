package com.team4.sogogi.order.event;

import com.team4.sogogi.order.domain.Order;

import java.time.LocalDate;

/**
 * 주문 변경 이벤트 (주문·수정·취소)
 * OrderService가 발행하고, 알림 리스너(SlackOrderNotifier)가 받는다.
 */
public record OrderChangedEvent(
        Type type,
        Long orderId,
        String email,
        long totalPrice,
        LocalDate deliveryDate
) {

    public enum Type {
        CREATED(":coffee: 새 주문이 들어왔습니다"),
        UPDATED(":pencil2: 주문이 수정되었습니다"),
        CANCELED(":x: 주문이 취소되었습니다");

        private final String title;

        Type(String title) {
            this.title = title;
        }

        public String title() {
            return title;
        }
    }

    public static OrderChangedEvent of(Type type, Order order) {
        return new OrderChangedEvent(type, order.getId(), order.getEmail(), order.getTotalPrice(), order.getDeliveryDate());
    }
}
