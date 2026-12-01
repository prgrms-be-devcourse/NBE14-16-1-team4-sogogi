package com.team4.sogogi.global.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS 설정: 프론트가 다른 주소(도메인·포트)에서 /api를 호출할 수 있게 허용한다.
 * 로컬 개발은 Vite 프록시를 써서 필요 없지만, 배포 후 프론트·백엔드 주소가 다르면 필요하다.
 * 허용 주소는 cors.allowed-origins(환경 변수 CORS_ALLOWED_ORIGINS)로 바꾼다.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    public WebConfig(@Value("${cors.allowed-origins}") String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}