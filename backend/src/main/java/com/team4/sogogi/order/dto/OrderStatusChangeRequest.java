package com.team4.sogogi.order.dto;

import com.team4.sogogi.order.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

/**
 * 관리자 주문 상태 변경 요청
 * 예: { "status": "SHIPPED" }
 */
public record OrderStatusChangeRequest(
        @NotNull(message = "변경할 상태는 필수입니다.")
        OrderStatus status
) {
}
