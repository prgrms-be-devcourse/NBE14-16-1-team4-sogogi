package com.team4.sogogi.order.event;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class SlackOrderNotifierTest {

    private OrderChangedEvent event(OrderChangedEvent.Type type) {
        return new OrderChangedEvent(type, 1L, "a@test.com", 15000, LocalDate.of(2026, 12, 2));
    }

    @Test
    void 메시지에_주문번호_이메일_금액_배송일이_들어간다() {
        assertThat(SlackOrderNotifier.message(event(OrderChangedEvent.Type.CREATED)))
                .contains("새 주문", "주문번호: 1", "a@test.com", "15,000원", "2026-12-02");
    }

    @Test
    void 수정_취소는_제목이_다르다() {
        assertThat(SlackOrderNotifier.message(event(OrderChangedEvent.Type.UPDATED))).contains("수정되었습니다");
        assertThat(SlackOrderNotifier.message(event(OrderChangedEvent.Type.CANCELED))).contains("취소되었습니다");
    }

    @Test
    void URL이_비어_있으면_아무것도_보내지_않는다() {
        assertThatCode(() -> new SlackOrderNotifier("").notify(event(OrderChangedEvent.Type.CREATED)))
                .doesNotThrowAnyException();
    }

    @Test
    void Webhook_호출이_실패해도_예외를_던지지_않는다() {
        // 열려 있지 않은 포트 → 연결 실패. 로그만 남기고 끝나야 한다 (주문에 영향 없음)
        assertThatCode(() -> new SlackOrderNotifier("http://localhost:1/hook").notify(event(OrderChangedEvent.Type.CREATED)))
                .doesNotThrowAnyException();
    }
}
