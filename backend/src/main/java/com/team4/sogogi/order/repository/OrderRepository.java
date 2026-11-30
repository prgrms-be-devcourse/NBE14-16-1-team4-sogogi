package com.team4.sogogi.order.repository;

import com.team4.sogogi.order.domain.Order;
import com.team4.sogogi.order.domain.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

// 관리자 주문 검색은 JpaSpecificationExecutor.findAll(Specification, Pageable) + OrderSpecifications를 쓴다.
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    List<Order> findByEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    // 이메일 병합 대상: 같은 이메일 + 같은 배송일 + 지정한 상태(ORDERED)의 가장 오래된 주문
    Optional<Order> findFirstByEmailIgnoreCaseAndDeliveryDateAndStatusOrderByIdAsc(
            String email, LocalDate deliveryDate, OrderStatus status);

    /**
     * 관리자 목록 N+1 방지: 한 페이지의 주문들을 주문 항목·상품과 함께 한 번에 읽는다.
     * 컬렉션 fetch join에 페이징을 같이 걸면 Hibernate가 전체를 메모리로 읽어 자르므로,
     * 페이징은 검색 쿼리에서 하고 여기서는 그 페이지의 id로만 조회한다.
     */
    @EntityGraph(attributePaths = {"orderItems", "orderItems.product"})
    List<Order> findWithItemsByIdIn(Collection<Long> ids);
}
