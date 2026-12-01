package com.team4.sogogi.order.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

/**
 * 주문·수정·취소 → Slack 알림
 * - AFTER_COMMIT: 주문 저장이 확정된 뒤에만 보낸다 (롤백된 주문은 알림 없음)
 * - @Async: 별도 스레드에서 보내서, Slack이 느려도 주문 응답은 기다리지 않는다
 * - 실패하면 로그만 남긴다. 주문은 이미 커밋돼서 영향 없음
 */
@Slf4j
@Component
public class SlackOrderNotifier {

    private final String webhookUrl;
    private final RestClient restClient = createRestClient();

    public SlackOrderNotifier(@Value("${slack.webhook-url:}") String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }

    /** Slack이 응답하지 않아도 알림 스레드가 멈추지 않도록 연결 2초·응답 3초 제한을 둔다 */
    private static RestClient createRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        return RestClient.builder().requestFactory(factory).build();
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notify(OrderChangedEvent event) {
        if (webhookUrl.isBlank()) {
            return; // URL이 없으면(로컬·테스트) 알림을 끈다
        }
        try {
            restClient.post()
                    .uri(webhookUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("text", message(event)))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Slack 주문 알림 실패 orderId={}: {}", event.orderId(), e.getMessage());
        }
    }

    static String message(OrderChangedEvent event) {
        return """
                %s
                • 주문번호: %d
                • 이메일: %s
                • 금액: %,d원
                • 배송일: %s""".formatted(event.type().title(), event.orderId(), event.email(),
                event.totalPrice(), event.deliveryDate());
    }
}
