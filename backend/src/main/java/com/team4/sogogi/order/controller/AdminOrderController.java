package com.team4.sogogi.order.controller;

import com.team4.sogogi.global.common.PageResponse;
import com.team4.sogogi.order.domain.OrderStatus;
import com.team4.sogogi.order.dto.AdminOrderSearchCondition;
import com.team4.sogogi.order.dto.OrderResponse;
import com.team4.sogogi.order.dto.OrderStatusChangeRequest;
import com.team4.sogogi.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "관리자 주문")
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    // 검색 조건은 @RequestParam으로 하나씩 받는다. 형식이 틀리면 MethodArgumentTypeMismatchException → 400 (입력값 미노출)
    @Operation(summary = "주문 검색 (페이징)",
            description = """
                    모든 조건은 선택이며 함께 쓰면 AND로 조합됩니다. 조건을 모두 비우면 전체 주문을 조회합니다.
                    page는 0부터, size 기본 10(최대 100), sort 기본 id,desc. 정렬 가능 항목: id, createdAt, deliveryDate""")
    @GetMapping
    public PageResponse<OrderResponse> search(
            @Parameter(description = "배송일 (yyyy-MM-dd)", example = "2026-11-27")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate deliveryDate,

            @Parameter(description = "상품명 일부 (대소문자 무시)", example = "원두")
            @RequestParam(required = false)
            String productName,

            @Parameter(description = "주문일 시작 (yyyy-MM-dd, 포함)", example = "2026-11-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @Parameter(description = "주문일 끝 (yyyy-MM-dd, 포함)", example = "2026-11-30")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @Parameter(description = "주문 상태")
            @RequestParam(required = false)
            OrderStatus status,

            @ParameterObject
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        AdminOrderSearchCondition condition =
                new AdminOrderSearchCondition(deliveryDate, productName, startDate, endDate, status);
        return orderService.search(condition, pageable);
    }

    @Operation(summary = "주문 배송 상태 변경",
            description = "허용 전이는 ORDERED → SHIPPED 입니다. 취소·배송된 주문이나 그 밖의 전이는 409, 없는 주문은 404.")
    @PutMapping("/{id}/status")
    public OrderResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrderStatusChangeRequest request
    ) {
        return orderService.changeStatus(id, request.status());
    }
}
