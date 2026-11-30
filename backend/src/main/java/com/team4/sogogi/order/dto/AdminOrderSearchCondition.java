package com.team4.sogogi.order.dto;

import com.team4.sogogi.order.domain.OrderStatus;

import java.time.LocalDate;

/**
 * 관리자 주문 검색 조건. 모든 값은 선택이고, 비어 있는 조건은 검색에서 빠진다. (모두 비면 전체 조회)
 *
 * @param deliveryDate 배송일(배송 그룹)
 * @param productName  상품명 일부 (대소문자 무시)
 * @param startDate    주문일 시작 (이날 0시부터)
 * @param endDate      주문일 끝 (이날 24시 전까지)
 * @param status       주문 상태
 */
public record AdminOrderSearchCondition(
        LocalDate deliveryDate,
        String productName,
        LocalDate startDate,
        LocalDate endDate,
        OrderStatus status
) {

    public AdminOrderSearchCondition {
        // 공백만 입력한 상품명은 조건이 없는 것으로 본다.
        productName = (productName == null || productName.isBlank()) ? null : productName.strip();
    }
}
