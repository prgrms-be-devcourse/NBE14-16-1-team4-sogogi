package com.team4.sogogi.order.domain;

import com.team4.sogogi.product.domain.Product;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class OrderTest {

    private Product product(String name, int price) {
        return Product.builder().name(name).category("커피콩").price(price).description("설명").build();
    }

    private Order order() {
        return Order.builder()
                .email("a@test.com").address("서울").postcode("06236")
                .deliveryDate(LocalDate.of(2026, 11, 30))
                .build();
    }

    @Test
    void 같은_상품을_추가하면_한_줄로_수량이_합산된다() {
        // given: 주문 하나와 상품 하나
        Order order = order();
        Product product = product("A", 5000);

        // when: 같은 상품을 1개, 2개 두 번 담는다
        order.addItem(product, 1);
        order.addItem(product, 2);

        // then: 주문 항목은 1줄이고, 수량은 3개
        assertThat(order.getOrderItems()).hasSize(1);
        assertThat(order.getOrderItems().get(0).getQuantity()).isEqualTo(3);
    }
    @Test
    void 다른_상품을_담으면_줄이_새로_추가된다(){
        // 주문 하나를 만든다.
        Order order = order();

        //상품 A를 만든다.
        Product product = product("A", 5000);
        order.addItem(product, 1);

        //상품 B를 만든다.
        Product product2 = product("B", 6000);
        order.addItem(product2, 2);
        assertThat(order.getOrderItems()).hasSize(2);
        assertThat(order.getOrderItems().get(1).getQuantity()).isEqualTo(2);
    }
    @Test
    void 주소를_바꾸면_주소와_우편번호가_바뀐다(){
        Order order = order();
        order.changeAddress("부산","48058");
        assertThat(order.getAddress()).isEqualTo("부산");
        assertThat(order.getPostcode()).isEqualTo("48058");
    }
}
