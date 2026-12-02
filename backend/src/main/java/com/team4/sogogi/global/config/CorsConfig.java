package com.team4.sogogi.global.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 배포 환경에서 프론트엔드(Vercel)가 다른 주소의 백엔드(Railway)를 호출할 수 있게 허용한다.
 * 로컬은 Vite 프록시를 거쳐 같은 주소로 요청하므로 CORS가 필요 없다.
 * 허용할 주소는 환경 변수 CORS_ALLOWED_ORIGINS로 받고, 비어 있으면 아무 주소도 허용하지 않는다.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    public CorsConfig(@Value("${cors.allowed-origins:}") String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        if (allowedOrigins.length == 0) {
            return;
        }
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
    }
}
