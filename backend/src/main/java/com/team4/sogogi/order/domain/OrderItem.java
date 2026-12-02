package com.team4.sogogi.order.domain;

import com.team4.sogogi.global.exception.BusinessException;
import com.team4.sogogi.global.exception.ErrorCode;
import com.team4.sogogi.product.domain.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "order_item")
public class OrderItem {
    /** 한 상품당 최대 주문 수량 (요청 검증·도메인 검증에 함께 사용) */
    public static final int MAX_QUANTITY = 999;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // 주문 당시 상품 정보 스냅샷 (외래키 없음: 상품을 수정·삭제해도 주문 내역은 그대로 유지)
    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false)
    private String productName;

    // 주문 당시 가격 (상품 가격이 바뀌어도 유지)
    @Column(nullable = false)
    private int price;

    @Column(nullable = false)
    private int quantity;

    @Builder
    public OrderItem(Product product, int quantity) {
        validateQuantity(quantity);
        this.productId = product.getId();
        this.productName = product.getName();
        this.price = product.getPrice();
        this.quantity = quantity;
    }

    // Order.addOrderItem()에서만 호출한다.
    void assignOrder(Order order) {
        this.order = order;
    }
    
    // 이 주문 항목이 해당 상품인지 (병합·수량 변경에서 상품을 찾을 때 사용)
    public boolean isProduct(Long productId) {
        return this.productId != null && this.productId.equals(productId);
    }

    public void changeQuantity(int quantity) {
        validateQuantity(quantity);
        this.quantity = quantity;
    }

    // 수량은 1 ~ MAX_QUANTITY. 요청 검증(@Min·@Max)을 거치지 않는 경로(병합 합산 등)도 여기서 막는다.
    private static void validateQuantity(int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE,
                    "한 상품의 주문 수량은 1~" + MAX_QUANTITY + "개여야 합니다. (합계: " + quantity + "개)");
        }
    }

    // int × int는 21억을 넘으면 넘치므로 long으로 계산한다.
    public long getTotalPrice() {
        return (long) price * quantity;
    }
}
