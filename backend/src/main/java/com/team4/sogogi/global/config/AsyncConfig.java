package com.team4.sogogi.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** @Async 사용 (주문 알림을 별도 스레드에서 보낸다) */
@Configuration
@EnableAsync
public class AsyncConfig {
}
