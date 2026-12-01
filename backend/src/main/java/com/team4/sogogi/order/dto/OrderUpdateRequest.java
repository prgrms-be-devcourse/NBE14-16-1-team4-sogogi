package com.team4.sogogi.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 주문 수정 요청 본문 (배송 전 주문의 배송지·상품 수량 변경)
 */
public record OrderUpdateRequest(
        @NotBlank(message = "주소는 필수입니다.")
        @Size(max = 255, message = "주소는 255자 이하여야 합니다.")
        String address,

        @NotBlank(message = "우편번호는 필수입니다.")
        @Size(max = 255, message = "우편번호는 255자 이하여야 합니다.")
        String postcode,

        @NotEmpty(message = "주문할 상품은 1개 이상이어야 합니다.")
        List<@Valid OrderItemRequest> items
) {

}
