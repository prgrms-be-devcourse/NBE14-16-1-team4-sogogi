package com.team4.sogogi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import java.util.TimeZone;
@SpringBootApplication
public class SogogiApplication {

    public static void main(String[] args) {
        // 서버 시간대를 한국 시간으로 고정: createdAt, 배송일 계산, 주문일 검색이 같은 기준을 쓴다
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));
        SpringApplication.run(SogogiApplication.class, args);
    }

}
