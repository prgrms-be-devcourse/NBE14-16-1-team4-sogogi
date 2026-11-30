package com.team4.sogogi.order.repository;

import com.team4.sogogi.order.domain.Order;
import com.team4.sogogi.order.domain.OrderItem;
import com.team4.sogogi.order.domain.OrderStatus;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

/**
 * 주문 검색 조건 모음. 조건 하나 = 메서드 하나.
 * 값이 없으면(null) {@link Specification#unrestricted()}를 돌려줘 그 조건은 검색에서 빠진다.
 * 사용 예: Specification.allOf(deliveredOn(date), hasStatus(status), ...)
 */
public final class OrderSpecifications {

    private static final char LIKE_ESCAPE = '\\';

    private OrderSpecifications() {
    }

    /** 배송일(배송 그룹)이 이날인 주문 */
    public static Specification<Order> deliveredOn(LocalDate deliveryDate) {
        if (deliveryDate == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get("deliveryDate"), deliveryDate);
    }

    /** 주문 상태가 이것인 주문 */
    public static Specification<Order> hasStatus(OrderStatus status) {
        if (status == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    /** 이날 0시 이후에 주문한 것 */
    public static Specification<Order> orderedFrom(LocalDate startDate) {
        if (startDate == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), startDate.atStartOfDay());
    }

    /**
     * 이날까지 주문한 것 (당일 포함).
     * createdAt은 시각까지 있으므로 "다음 날 0시 미만"으로 비교해야 끝 날짜 하루 전체가 들어온다.
     */
    public static Specification<Order> orderedUntil(LocalDate endDate) {
        if (endDate == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.lessThan(root.get("createdAt"), endDate.plusDays(1).atStartOfDay());
    }

    /**
     * 주문 항목 중 상품명에 검색어가 들어간 것이 하나라도 있는 주문 (대소문자 무시).
     * JOIN 대신 EXISTS 서브쿼리를 써서 한 주문이 여러 번 나오거나 페이지 개수가 틀어지지 않게 한다.
     */
    public static Specification<Order> containsProduct(String productName) {
        if (productName == null || productName.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + escapeLike(productName.strip().toLowerCase()) + "%";
        return (root, query, cb) -> {
            Subquery<Long> sub = query.subquery(Long.class);
            Root<OrderItem> item = sub.from(OrderItem.class);
            sub.select(item.get("id"))
                    .where(
                            cb.equal(item.get("order"), root),
                            cb.like(cb.lower(item.get("product").get("name")), pattern, LIKE_ESCAPE)
                    );
            return cb.exists(sub);
        };
    }

    // 검색어에 들어 있는 %, _ 를 와일드카드가 아닌 글자 그대로 찾도록 이스케이프한다.
    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
