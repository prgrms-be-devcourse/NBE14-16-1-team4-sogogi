package com.team4.sogogi.order.domain;

import com.team4.sogogi.global.common.BaseTimeEntity;
import com.team4.sogogi.global.exception.BusinessException;
import com.team4.sogogi.global.exception.ErrorCode;
import com.team4.sogogi.product.domain.Product;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// ORDER는 SQL 예약어라서 테이블 이름을 orders로 둔다.
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "orders")
public class Order extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String postcode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    // 배송 그룹 (DeliveryPolicy가 주문 시각으로 계산한 배송일)
    @Column(name = "delivery_date", nullable = false)
    private LocalDate deliveryDate;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> orderItems = new ArrayList<>();

    @Builder
    public Order(String email, String address, String postcode, LocalDate deliveryDate) {
        this.email = email;
        this.address = address;
        this.postcode = postcode;
        this.deliveryDate = deliveryDate;
        this.status = OrderStatus.ORDERED;
    }

    // 양방향 연관관계를 한 번에 맞춘다.
    public void addOrderItem(OrderItem orderItem) {
        orderItems.add(orderItem);
        orderItem.assignOrder(this);
    }

    // 같은 상품이 이미 있으면 수량을 합치고, 없으면 새 주문 항목으로 추가한다.
    public void addItem(Product product, int quantity) {
        orderItems.stream()
                .filter(item -> isSameProduct(item.getProduct(), product))
                .findFirst()
                .ifPresentOrElse(
                        item -> {
                            int merged = item.getQuantity() + quantity;
                            if (merged > OrderItem.MAX_QUANTITY) {
                                throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE,
                                        "한 상품은 최대 " + OrderItem.MAX_QUANTITY + "개까지 주문할 수 있습니다. (이미 주문한 수량: " + item.getQuantity() + "개)");
                            }
                            item.changeQuantity(merged);
                        },
                        () -> addOrderItem(OrderItem.builder()
                                .product(product)
                                .quantity(quantity)
                                .build())
                );
    }
    // 저장된 상품은 id로, 저장 전 상품(단위 테스트)은 같은 객체인지로 비교한다.
    private boolean isSameProduct(Product a, Product b) {
        if (a == b) {
            return true;
        }
        return a.getId() != null && a.getId().equals(b.getId());
    }

    // 이메일만 같고 주소가 다른 주문 병합 시 최신 주문의 배송지로 갱신한다.
    public void changeAddress(String address, String postcode) {
        this.address = address;
        this.postcode = postcode;
    }

    /**
     * 관리자 상태 변경. 허용 전이는 ORDERED → SHIPPED 하나뿐이다.
     * 취소된 주문, 이미 배송된 주문, 그 밖의 전이는 409로 막는다.
     */
    public void changeStatus(OrderStatus target) {
        if (this.status == OrderStatus.CANCELED) {
            throw new BusinessException(ErrorCode.ORDER_ALREADY_CANCELED, "id=" + id);
        }
        if (this.status == OrderStatus.SHIPPED) {
            throw new BusinessException(ErrorCode.ORDER_ALREADY_SHIPPED, "id=" + id);
        }
        if (target != OrderStatus.SHIPPED) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATUS_TRANSITION,
                    this.status + " → " + target);
        }
        this.status = target;
    }

    public long getTotalPrice() {
        return orderItems.stream()
                .mapToLong(OrderItem::getTotalPrice)
                .sum();
    }

    // 밖에서 목록을 직접 바꾸지 못하도록 복사본을 준다. (Lombok getter 대신 사용)
    public List<OrderItem> getOrderItems() {
        return List.copyOf(orderItems);
    }

    // 배송 전(ORDERED)만 수정·취소할 수 있다. 취소된 주문과 배송된 주문은 서로 다른 에러로 알린다.
    private void check() {
        if (status == OrderStatus.CANCELED) {
            throw new BusinessException(ErrorCode.ORDER_ALREADY_CANCELED, "id=" + id);
        }
        if (status == OrderStatus.SHIPPED) {
            throw new BusinessException(ErrorCode.ORDER_ALREADY_SHIPPED, "id=" + id);
        }
    }

    // 고객 주문 취소: 행을 지우지 않고 상태만 CANCELED로 바꾼다. (팀 결정: 소프트 삭제)
    public void cancel() {
        check();
        this.status = OrderStatus.CANCELED;
    }

    // 고객 주문 수정: 배송지 변경
    public void update(String address, String postcode) {
        check();
        changeAddress(address, postcode);
    }

    // 고객 주문 수정: 주문에 있는 상품의 수량 변경
    public void changeItemQuantity(Long productId, int quantity) {
        check();
        orderItems.stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT_VALUE, "주문에 없는 상품입니다. productId=" + productId))
                .changeQuantity(quantity);
    }
}
