package com.team4.sogogi.order.domain;

import com.team4.sogogi.global.exception.BusinessException;
import com.team4.sogogi.product.domain.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderTest {

    private long nextProductId = 1;

    // 저장된 상품처럼 id를 붙인다. (OrderItem은 상품 id로 같은 상품인지 판단)
    private Product product(String name, int price) {
        Product product = Product.builder().name(name).category("커피콩").price(price).description("설명").build();
        ReflectionTestUtils.setField(product, "id", nextProductId++);
        return product;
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

    @Test
    void 합산_수량이_최대치까지는_허용된다() {
        Order order = order();
        Product product = product("A", 5000);

        order.addItem(product, OrderItem.MAX_QUANTITY - 1);
        order.addItem(product, 1);

        assertThat(order.getOrderItems().get(0).getQuantity()).isEqualTo(OrderItem.MAX_QUANTITY);
    }

    @Test
    void 한_요청에_같은_상품이_나뉘어_들어와도_합산이_최대치를_넘으면_예외() {
        Order order = order();
        Product product = product("A", 5000);
        order.addItem(product, 500);

        assertThatThrownBy(() -> order.addItem(product, 500))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("합계: 1000개");
        assertThat(order.getOrderItems().get(0).getQuantity()).isEqualTo(500);   // 실패 시 수량은 그대로
    }

    @Test
    void 주문_항목_수량을_범위_밖으로_만들면_예외() {
        Product product = product("A", 5000);

        assertThatThrownBy(() -> OrderItem.builder().product(product).quantity(0).build())
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> OrderItem.builder().product(product).quantity(OrderItem.MAX_QUANTITY + 1).build())
                .isInstanceOf(BusinessException.class);
    }
    
    @Test
    void 주문_항목은_주문_당시_상품명과_가격을_보관한다() {
        Order order = order();
        Product product = product("A", 5000);
        order.addItem(product, 1);

        product.update("A-이름변경", "커피콩", 9000, "설명");   // 주문 후 상품 수정

        OrderItem item = order.getOrderItems().get(0);
        assertThat(item.getProductName()).isEqualTo("A");
        assertThat(item.getPrice()).isEqualTo(5000);
    }
}
