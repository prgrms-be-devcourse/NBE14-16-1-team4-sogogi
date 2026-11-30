package com.team4.sogogi.order.controller;

import com.team4.sogogi.order.domain.DeliveryPolicy;
import com.team4.sogogi.order.domain.Order;
import com.team4.sogogi.order.domain.OrderItem;
import com.team4.sogogi.order.domain.OrderStatus;
import com.team4.sogogi.product.domain.Product;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager em;

    @Autowired
    private DeliveryPolicy deliveryPolicy;

    private Product saveProduct(String name, int price) {
        Product product = Product.builder()
                .name(name).category("커피콩").price(price).description("설명")
                .build();
        em.persist(product);
        return product;
    }

    private Order saveOrder(String email, LocalDate deliveryDate, Product product) {
        Order order = Order.builder()
                .email(email).address("서울").postcode("06236")
                .deliveryDate(deliveryDate)
                .build();
        order.addOrderItem(OrderItem.builder().product(product).quantity(1).build());
        em.persist(order);
        em.flush();
        return order;
    }

    private static String orderBody(String email, long productId, int quantity) {
        return """
                {
                  "email": "%s",
                  "address": "서울시 강남구",
                  "postcode": "06236",
                  "items": [{ "productId": %d, "quantity": %d }]
                }
                """.formatted(email, productId, quantity);
    }

    @Test
    void 선택한_배송일의_주문만_조회된다() throws Exception {
        Product product = saveProduct("A", 5000);
        Order target = saveOrder("a@example.com", LocalDate.of(2026, 11, 27), product);
        saveOrder("b@example.com", LocalDate.of(2026, 11, 28), product);

        mockMvc.perform(get("/api/admin/orders").param("deliveryDate", "2026-11-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].orderId").value(target.getId()))
                .andExpect(jsonPath("$.content[0].deliveryDate").value("2026-11-27"));
    }

    @Test
    void 조건을_모두_비우면_전체_주문을_최신순으로_조회한다() throws Exception {
        Product product = saveProduct("A", 5000);
        Order older = saveOrder("a@example.com", LocalDate.of(2026, 11, 27), product);
        Order newer = saveOrder("b@example.com", LocalDate.of(2026, 11, 28), product);

        mockMvc.perform(get("/api/admin/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].orderId").value(newer.getId()))
                .andExpect(jsonPath("$.content[1].orderId").value(older.getId()));
    }

    @Test
    void 한_페이지에는_size만큼만_조회되고_전체_개수와_페이지_수를_알려준다() throws Exception {
        Product product = saveProduct("A", 5000);
        for (int i = 0; i < 5; i++) {
            saveOrder("user" + i + "@example.com", LocalDate.of(2026, 11, 27), product);
        }

        mockMvc.perform(get("/api/admin/orders").param("page", "2").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void 페이지_크기는_최대_100건으로_제한된다() throws Exception {
        mockMvc.perform(get("/api/admin/orders").param("size", "10000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void 상품명_일부로_검색하면_대소문자_무시하고_그_상품이_든_주문만_한_번씩_나온다() throws Exception {
        Product coffee = saveProduct("Colombia Coffee", 5000);
        Product coffee2 = saveProduct("Kenya Coffee", 6000);
        Product tea = saveProduct("Green Tea", 3000);
        Order both = saveOrder("a@example.com", LocalDate.of(2026, 11, 27), coffee);
        both.addOrderItem(OrderItem.builder().product(coffee2).quantity(1).build());
        saveOrder("b@example.com", LocalDate.of(2026, 11, 27), tea);
        em.flush();

        mockMvc.perform(get("/api/admin/orders").param("productName", "coffee"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].orderId").value(both.getId()))
                .andExpect(jsonPath("$.content[0].items.length()").value(2));
    }

    @Test
    void 상품명의_퍼센트_기호는_와일드카드가_아닌_글자로_검색한다() throws Exception {
        Product product = saveProduct("A", 5000);
        saveOrder("a@example.com", LocalDate.of(2026, 11, 27), product);

        mockMvc.perform(get("/api/admin/orders").param("productName", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void 주문일_기간으로_검색하면_끝_날짜_당일_주문까지_포함한다() throws Exception {
        Product product = saveProduct("A", 5000);
        Order before = saveOrder("a@example.com", LocalDate.of(2026, 11, 2), product);
        Order first = saveOrder("b@example.com", LocalDate.of(2026, 11, 2), product);
        Order last = saveOrder("c@example.com", LocalDate.of(2026, 11, 6), product);
        Order after = saveOrder("d@example.com", LocalDate.of(2026, 11, 7), product);
        forceCreatedAt(before, LocalDateTime.of(2026, 10, 31, 23, 59, 59));
        forceCreatedAt(first, LocalDateTime.of(2026, 11, 1, 0, 0));
        forceCreatedAt(last, LocalDateTime.of(2026, 11, 5, 23, 59, 59));
        forceCreatedAt(after, LocalDateTime.of(2026, 11, 6, 0, 0));

        mockMvc.perform(get("/api/admin/orders")
                        .param("startDate", "2026-11-01")
                        .param("endDate", "2026-11-05")
                        .param("sort", "id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].orderId").value(first.getId()))
                .andExpect(jsonPath("$.content[1].orderId").value(last.getId()));
    }

    @Test
    void 주문_상태로_검색한다() throws Exception {
        Product product = saveProduct("A", 5000);
        saveOrder("a@example.com", LocalDate.of(2026, 11, 27), product);
        Order canceled = saveOrder("b@example.com", LocalDate.of(2026, 11, 27), product);
        forceStatus(canceled, OrderStatus.CANCELED);

        mockMvc.perform(get("/api/admin/orders").param("status", "CANCELED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].orderId").value(canceled.getId()))
                .andExpect(jsonPath("$.content[0].status").value("CANCELED"));
    }

    @Test
    void 여러_조건을_조합해_검색한다() throws Exception {
        Product coffee = saveProduct("Coffee", 5000);
        Product tea = saveProduct("Tea", 3000);
        Order target = saveOrder("a@example.com", LocalDate.of(2026, 11, 27), coffee);
        saveOrder("b@example.com", LocalDate.of(2026, 11, 28), coffee);  // 배송일 다름
        saveOrder("c@example.com", LocalDate.of(2026, 11, 27), tea);     // 상품 다름
        Order shipped = saveOrder("d@example.com", LocalDate.of(2026, 11, 27), coffee);
        forceStatus(shipped, OrderStatus.SHIPPED);                       // 상태 다름

        mockMvc.perform(get("/api/admin/orders")
                        .param("deliveryDate", "2026-11-27")
                        .param("productName", "coffee")
                        .param("status", "ORDERED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].orderId").value(target.getId()));
    }

    @Test
    void 주문일_시작이_끝보다_늦으면_400() throws Exception {
        mockMvc.perform(get("/api/admin/orders")
                        .param("startDate", "2026-11-10")
                        .param("endDate", "2026-11-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"));
    }

    @Test
    void 허용하지_않은_항목으로_정렬하면_400() throws Exception {
        mockMvc.perform(get("/api/admin/orders").param("sort", "email,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"));
    }

    @Test
    void 없는_상태값으로_검색하면_400() throws Exception {
        mockMvc.perform(get("/api/admin/orders").param("status", "DELIVERED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"));
    }

    @Test
    void 같은_이메일_주문은_병합되어_1건으로_보인다() throws Exception {
        Product a = saveProduct("A", 5000);
        Product b = saveProduct("B", 3000);
        em.flush();

        // 같은 이메일로 두 번 주문 (같은 배송 그룹)
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody("a@example.com", a.getId(), 1)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody("a@example.com", b.getId(), 2)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/admin/orders")
                        .param("deliveryDate", deliveryPolicy.getDeliveryDateKorea().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].items.length()").value(2))
                .andExpect(jsonPath("$.content[0].totalPrice").value(5000 + 3000 * 2));
    }

    @Test
    void 배송일_형식이_틀리면_400() throws Exception {
        mockMvc.perform(get("/api/admin/orders").param("deliveryDate", "2026-13-40"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"));
    }

    private static String statusBody(String status) {
        return """
                { "status": "%s" }
                """.formatted(status);
    }

    // 이 테스트는 관리자 상태 변경 API만 검증하므로, 다른 API(취소 등)를 거치지 않고 DB 값을 직접 바꿔 준비한다.
    private void forceStatus(Order order, OrderStatus status) {
        em.createQuery("update Order o set o.status = :status where o.id = :id")
                .setParameter("status", status)
                .setParameter("id", order.getId())
                .executeUpdate();
        em.clear();
    }

    // created_at은 저장 시각이 자동으로 들어가므로 기간 검색 테스트를 위해 직접 바꾼다.
    private void forceCreatedAt(Order order, LocalDateTime createdAt) {
        em.createQuery("update Order o set o.createdAt = :createdAt where o.id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", order.getId())
                .executeUpdate();
        em.clear();
    }

    @Test
    void 주문_상태를_SHIPPED로_바꾸면_고객_조회에도_반영된다() throws Exception {
        Product product = saveProduct("A", 5000);
        Order order = saveOrder("a@example.com", LocalDate.of(2026, 11, 27), product);

        mockMvc.perform(put("/api/admin/orders/{id}/status", order.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("SHIPPED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(order.getId()))
                .andExpect(jsonPath("$.status").value("SHIPPED"));

        em.flush();
        em.clear();

        mockMvc.perform(get("/api/orders").param("email", "a@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(order.getId()))
                .andExpect(jsonPath("$[0].status").value("SHIPPED"));
    }

    @Test
    void 취소된_주문의_상태를_바꾸면_409() throws Exception {
        Product product = saveProduct("A", 5000);
        Order order = saveOrder("a@example.com", LocalDate.of(2026, 11, 27), product);
        forceStatus(order, OrderStatus.CANCELED);

        mockMvc.perform(put("/api/admin/orders/{id}/status", order.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("SHIPPED")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_ALREADY_CANCELED"));
    }

    @Test
    void 이미_배송된_주문을_다시_바꾸면_409() throws Exception {
        Product product = saveProduct("A", 5000);
        Order order = saveOrder("a@example.com", LocalDate.of(2026, 11, 27), product);
        forceStatus(order, OrderStatus.SHIPPED);

        mockMvc.perform(put("/api/admin/orders/{id}/status", order.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("SHIPPED")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_ALREADY_SHIPPED"));
    }

    @Test
    void SHIPPED_외의_상태로_바꾸면_409() throws Exception {
        Product product = saveProduct("A", 5000);
        Order order = saveOrder("a@example.com", LocalDate.of(2026, 11, 27), product);

        mockMvc.perform(put("/api/admin/orders/{id}/status", order.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("CANCELED")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_ORDER_STATUS_TRANSITION"));
    }

    @Test
    void 없는_주문의_상태를_바꾸면_404() throws Exception {
        mockMvc.perform(put("/api/admin/orders/{id}/status", 999999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("SHIPPED")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    @Test
    void 상태가_없으면_400() throws Exception {
        mockMvc.perform(put("/api/admin/orders/{id}/status", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"));
    }

    @Test
    void 없는_상태값이면_400() throws Exception {
        mockMvc.perform(put("/api/admin/orders/{id}/status", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("DELIVERED")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT_VALUE"));
    }
}
