package com.team4.sogogi.global.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 페이지 응답 본문.
 * Spring의 Page(PageImpl)를 그대로 JSON으로 내보내면 형식이 버전마다 달라질 수 있어 필요한 값만 담는다.
 * { "content": [...], "page": 0, "size": 10, "totalElements": 42, "totalPages": 5 }
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
