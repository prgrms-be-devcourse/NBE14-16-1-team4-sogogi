package com.team4.sogogi.global.initData;

import com.team4.sogogi.product.domain.Product;
import com.team4.sogogi.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

/**
 * 개발 환경 (dev)과 배포 환경 (prod)에서 서버가 시작될 때 원두 상품 4종을 자동으로 등록한다.
 * 배포 DB에 상품이 이미 있으면 다시 넣지 않는다.
 * 테스트 (test)에서는 실행되지 않는다.
 * 테스트는 빈 DB에서 필요한 데이터를 직접 만든다.
 * 주의: {@code @SpringBootTest} 테스트에는 {@code @ActiveProfiles("test")}를 붙여야 이 데이터가 섞이지 않는다.
 */
@Profile({"dev", "prod"})
@Configuration
@RequiredArgsConstructor
public class BaseInitData {

    private final ProductRepository productRepository;

    @Bean
    ApplicationRunner baseInitDataApplicationRunner() {
        return args -> initProducts();
    }

    private void initProducts() {
        // 이미 상품이 있으면 다시 넣지 않는다.
        if (productRepository.count() > 0) {
            return;
        }

        productRepository.saveAll(List.of(
                product("Columbia Nariñó", 5000, """
                        산미와 단맛이 균형 잡힌 콜롬비아 원두
                        산지: 콜롬비아 나리뇨
                        향미: 오렌지, 캐러멜, 밀크초콜릿
                        로스팅: 미디엄
                        추천 추출: 핸드드립, 에스프레소"""),
                product("Brazil Serra Do Caparaó", 6000, """
                        고소하고 묵직한 바디감의 브라질 원두
                        산지: 브라질 세하 두 카파라오
                        향미: 견과류, 다크초콜릿, 흑설탕
                        로스팅: 미디엄 다크
                        추천 추출: 에스프레소, 모카포트, 라테"""),
                product("Ethiopia Yirgacheffe", 7000, """
                        꽃향과 과일향이 풍부한 에티오피아 원두
                        산지: 에티오피아 예가체프
                        향미: 자스민, 레몬, 복숭아
                        로스팅: 라이트
                        추천 추출: 핸드드립, 콜드브루"""),
                product("Guatemala Antigua", 6500, """
                        초콜릿 풍미와 스모키한 여운의 과테말라 원두
                        산지: 과테말라 안티구아
                        향미: 코코아, 스모키, 구운 아몬드
                        로스팅: 미디엄 다크
                        추천 추출: 에스프레소, 프렌치프레스""")
        ));
    }

    private Product product(String name, int price, String description) {
        return Product.builder()
                .name(name)
                .category("커피콩")
                .price(price)
                .description(description)
                .build();
    }
}
