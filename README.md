<div align="center">

<img src="frontend/public/logo.svg" width="88" alt="Grids & Circles 로고" />

# Grids & Circles

**작은 로컬 카페의 원두 주문·관리 서비스**

오후 2시 마감으로 배송 그룹을 나누고, 같은 이메일로 들어온 주문은 배송 전 한 건으로 합칩니다.

<a href="https://sogogi.tmdghks.dev"><img alt="주문하기" src="https://img.shields.io/badge/%E2%98%95_%EC%A3%BC%EB%AC%B8%ED%95%98%EA%B8%B0-sogogi.tmdghks.dev-c9a66b?style=flat-square&labelColor=1c1410" /></a>
<a href="https://sogogi.tmdghks.dev/admin/products"><img alt="관리자 화면" src="https://img.shields.io/badge/%EA%B4%80%EB%A6%AC%EC%9E%90_%ED%99%94%EB%A9%B4-%2Fadmin-c9a66b?style=flat-square&labelColor=1c1410" /></a>
<a href="https://sogogi-api.tmdghks.dev/swagger-ui/index.html"><img alt="API 문서" src="https://img.shields.io/badge/API_%EB%AC%B8%EC%84%9C-Swagger-c9a66b?style=flat-square&labelColor=1c1410&logo=swagger&logoColor=white" /></a>

`Java 25` · `Spring Boot 4.2` · `JPA` · `MySQL` · `React 19` · `Vite 8` · `Railway` · `Vercel`

<sub>백엔드 데브코스 14기 16회차 1차 프로젝트 · 4팀 소고기 · 2026.11.26 ~ 12.03</sub>

</div>

<img alt="주문하기 화면" src="docs/screenshots/1-order.png" />

---

## 📌 목차
1. [프로젝트 소개](#-프로젝트-소개)
2. [핵심 비즈니스 규칙](#-핵심-비즈니스-규칙)
3. [주요 기능](#-주요-기능)
4. [화면](#-화면)
5. [기술 스택](#-기술-스택)
6. [시스템 구성](#-시스템-구성)
7. [ERD](#-erd)
8. [API 명세](#-api-명세)
9. [예외 처리 정책](#-예외-처리-정책)
10. [테스트](#-테스트)
11. [패키지 구조](#-패키지-구조)
12. [팀 구성 및 역할](#-팀-구성-및-역할)
13. [협업 방식](#-협업-방식)
14. [트러블슈팅](#-트러블슈팅)
15. [배운 점](#-배운-점)
16. [일정](#-일정)
17. [심화 과제](#-심화-과제)
18. [실행 방법](#-실행-방법)

---

## 📖 프로젝트 소개

**'Grids & Circles'**는 작은 로컬 카페입니다. 고객은 온라인 웹사이트에서 커피 원두 패키지를 주문하고,
카페는 **전날 오후 2시부터 당일 오후 2시까지의 주문을 모아 하루 한 번** 배송합니다.

이 프로젝트의 목표는 다음과 같습니다.

- RESTful한 **CRUD API**를 직접 설계하고 구현하며 백엔드의 기본 구조를 익힌다.
- **Controller - Service - Repository** 계층을 분리하고 예외 처리를 체계화한다.
- ERD를 설계하고 실제 DB와 연동한다.
- 역할 분담, 브랜치 전략, 코드 리뷰, CI를 통해 **팀 협업**을 경험한다.

---

## ⏰ 핵심 비즈니스 규칙

### 1. 오후 2시 마감 (배송 그룹 분리)
| 주문 시각 (한국 시각) | 배송 그룹 |
|---|---|
| 전날 14:00:00 ~ 당일 13:59:59 | **당일** 배송 |
| 당일 14:00:00 이후 | **다음 날** 배송 |

> 고객 안내 문구: "당일 오후 2시 이후의 주문 건은 다음 날 배송이 시작됩니다."

### 2. 이메일 기준 주문 병합
- 회원가입 없이 **이메일 주소로 고객을 구분**합니다. (대소문자 무시)
- 같은 이메일로 **같은 배송 그룹 안에서** 여러 번 주문하면 **배송 전(`ORDERED`) 주문 하나로 합쳐** 배송합니다.
- 같은 상품을 다시 주문하면 줄이 늘지 않고 **수량이 합산**되며, 배송지는 **최신 주문의 주소**로 바뀝니다.
- 한 상품의 주문 수량은 **1 ~ 999개**입니다. 합산 결과가 999개를 넘어도 400으로 막습니다.

### 3. 주문 상태
```mermaid
stateDiagram-v2
    [*] --> ORDERED: 주문 생성
    ORDERED --> SHIPPED: 관리자 배송 완료
    ORDERED --> CANCELED: 고객 취소
    SHIPPED --> [*]
    CANCELED --> [*]
```
- 수정·취소는 **배송 전(`ORDERED`)** 에만 가능합니다.
- **주문 수정**으로는 배송지와 이미 담긴 상품의 수량만 바꿀 수 있습니다. 상품을 **추가**하려면 같은 이메일로 다시 주문(자동 병합)하고, 상품을 **빼려면** 주문을 취소한 뒤 다시 주문합니다.
- 허용된 상태 변경 규칙은 `Order` 도메인 메서드(`changeStatus`)에 모아 두었습니다.

### 설계 포인트
- 배송 그룹 계산은 `DeliveryPolicy`로 분리했습니다. **서버 시간대와 상관없이 한국 시각(`Asia/Seoul`) 기준**으로 계산하며, DB에 의존하지 않아 경계값(13:59:59 / 14:00:00)을 단위 테스트로 검증합니다.

---

## ✨ 주요 기능

### 👤 고객
- 원두 상품 목록 조회, **상세설명 모달**(산지·향미·로스팅·추천 추출)에서 바로 담기
- 장바구니 담기·수량 변경(+/− 또는 직접 입력, 최대 999개), 주문 (이메일·주소·우편번호 입력)
- 이메일로 내 주문 조회
- 배송 전 주문 수정(배송지·수량)·취소

### 🛠️ 관리자
- 상품 등록·조회·수정·삭제 (상세설명 최대 2000자, 주문된 상품도 삭제 가능 — 과거 주문 내역은 그대로 유지)
- 주문 **검색** (배송일·상품명·주문일 기간·상태) + **페이지네이션**·정렬
- 상태별 주문 건수 확인, 배송 완료 처리
- 주문·수정·취소 시 **Slack 알림** (커밋 후 비동기 전송)

---

## 🖼️ 화면

### 고객
| 주문하기 (상품 목록·장바구니) | 상품 상세설명 |
|---|---|
| <img alt="주문하기" src="docs/screenshots/1-order.png" /> | <img alt="상품 상세설명" src="docs/screenshots/2-product-detail.png" /> |

| 내 주문 조회·수정·취소 |
|---|
| <img alt="내 주문" src="docs/screenshots/3-my-orders.png" width="640" /> |

### 관리자
| 상품 관리 | 상품 수정 (상세설명 2000자) |
|---|---|
| <img alt="상품 관리" src="docs/screenshots/4-admin-products.png" /> | <img alt="상품 수정" src="docs/screenshots/5-admin-product-edit.png" /> |

**주문 관리 (상태별 건수 · 검색 · 페이지네이션)**

<img alt="주문 관리" src="docs/screenshots/6-admin-orders.png" />
<img alt="주문 관리 페이지 이동" src="docs/screenshots/7-admin-orders-pagination.png" />

### 화면 주소
| 주소 | 화면 |
|---|---|
| `/` | 주문하기 (상품 목록·장바구니·주문) |
| `/orders` | 내 주문 조회·수정·취소 |
| `/admin/products` | 관리자 상품 관리 |
| `/admin/orders` | 관리자 주문 관리 |

> 관리자 인증은 과제 범위(회원가입 없음) 밖이라 구현하지 않았습니다.

---

## 🧰 기술 스택

| 구분 | 기술 |
|---|---|
| **Backend** | Java 25, Spring Boot 4.2, Spring Data JPA (Specification), Bean Validation, Lombok |
| **Event·알림** | Spring 이벤트(`@TransactionalEventListener`) + `@Async`, Slack Incoming Webhook (`RestClient`) |
| **Database** | H2 (개발·테스트, 메모리 DB) · MySQL (`prod` 프로필) |
| **Frontend** | React 19, Vite 8, React Router 7, Axios |
| **Test** | JUnit (Jupiter, `@ParameterizedTest`), Mockito, MockMvc, Postman |
| **Docs** | Swagger (springdoc-openapi 3.1) |
| **CI** | GitHub Actions (백엔드 테스트 · 프론트 lint/build) |
| **Deploy** | Railway (백엔드, Dockerfile · MySQL) · Vercel (프론트엔드) · Cloudflare DNS (커스텀 도메인, HTTPS) |
| **Build** | Gradle (Kotlin DSL), npm |
| **Design** | 직접 제작한 SVG 일러스트·로고, Pretendard · DM Serif Display · Noto Serif KR (모두 SIL OFL) |
| **Collaboration** | GitHub (Issues·PR·Projects), Notion, Slack |

---

## 🏗️ 시스템 구성

```mermaid
flowchart LR
    C[고객 화면<br/>React] -->|/api · JSON| P[Vite 프록시]
    A[관리자 화면<br/>React] -->|/api · JSON| P
    P --> S[Spring Boot API Server<br/>:8080]
    S --> DB[(H2 / MySQL)]
    S -.->|커밋 후 비동기| SL[Slack 채널]
```

### 배포 구성
```mermaid
flowchart LR
    U[브라우저] -->|HTTPS| V[Vercel<br/>sogogi.tmdghks.dev<br/>React 빌드]
    U -->|HTTPS · /api · CORS 허용| R[Railway<br/>sogogi-api.tmdghks.dev<br/>Spring Boot · prod]
    R --> M[(Railway MySQL)]
    R -.->|커밋 후 비동기| SL[Slack 채널]
    D[Cloudflare DNS<br/>CNAME · DNS 전용] -.-> V
    D -.-> R
```
- 로컬에서는 Vite 프록시가 `/api`를 백엔드로 넘기지만, 배포 환경에서는 프론트가 `VITE_API_BASE_URL`(백엔드 주소)로 직접 요청하고 백엔드가 `CORS_ALLOWED_ORIGINS`로 프론트 주소를 허용합니다.
- 프론트와 백엔드 모두 HTTPS라 Mixed Content 차단이 없습니다. 인증서는 Vercel·Railway가 자동 발급합니다.

### 요청 처리 흐름
```
Client 요청
  → Controller   : 요청 DTO 검증(@Valid), 응답 DTO 변환
  → Service      : 비즈니스 로직 (2시 마감, 주문 병합, 상태 검증, 검색 조건 조합)
  → Repository   : Spring Data JPA (+ Specification으로 동적 검색)
  → DB
  ← 응답 DTO 반환 / 예외 발생 시 GlobalExceptionHandler가 공통 에러 응답 반환
  ⇢ 주문·수정·취소가 커밋되면 OrderChangedEvent → SlackOrderNotifier가 별도 스레드에서 Slack 전송
     (Slack이 느리거나 실패해도 주문 응답에는 영향 없음, 연결 2초·응답 3초 타임아웃)
```

---

## 🗂️ ERD

```mermaid
erDiagram
    ORDERS  ||--|{ ORDER_ITEM : "포함"

    PRODUCT {
        bigint id PK
        varchar name
        varchar category
        int price
        varchar description "최대 2000자"
        datetime created_at
        datetime updated_at
    }
    ORDERS {
        bigint id PK
        varchar email
        varchar address
        varchar postcode
        varchar status "ORDERED / SHIPPED / CANCELED"
        date delivery_date "배송 그룹"
        datetime created_at
        datetime updated_at
    }
    ORDER_ITEM {
        bigint id PK
        bigint order_id FK
        bigint product_id "외래키 없음 (값으로 보관)"
        varchar product_name "주문 당시 상품명"
        int price "주문 당시 가격"
        int quantity "1 ~ 999"
    }
```

### 설계 의도
- **`ORDER_ITEM` 분리:** 상품과 주문은 N:M 관계이므로 중간 테이블로 풀어 1:N 두 개로 구성했습니다.
- **상품 정보 스냅샷:** `ORDER_ITEM`에 주문 당시 상품 id·이름·가격을 **값으로** 저장하고 상품 테이블과 외래키로 묶지 않았습니다. 상품 이름·가격을 바꾸거나 상품을 삭제해도 과거 주문 내역은 그대로 남습니다.
  - `ON DELETE SET NULL`이 아니라 외래키를 없앤 이유: 상품 id가 사라지면 주문 수정(상품 id로 수량 변경)과 상품 이미지 표시가 깨지기 때문입니다.
- **`delivery_date` 저장:** 배송 그룹을 컬럼으로 저장해 그룹별 조회와 이메일 병합 시 조회 조건을 단순하게 만들었습니다.

---

## 📡 API 명세

### 상품 (Product)
| 기능 | Method | URL | 사용자 |
|---|---|---|---|
| 상품 등록 | `POST` | `/api/products` | 관리자 |
| 상품 목록 조회 | `GET` | `/api/products` | 고객·관리자 |
| 상품 단건 조회 | `GET` | `/api/products/{id}` | 고객·관리자 |
| 상품 수정 | `PUT` | `/api/products/{id}` | 관리자 |
| 상품 삭제 (주문 이력이 있어도 가능) | `DELETE` | `/api/products/{id}` | 관리자 |

### 주문 (Order)
| 기능 | Method | URL | 사용자 |
|---|---|---|---|
| 주문 생성 (2시 마감·병합 적용) | `POST` | `/api/orders` | 고객 |
| 내 주문 조회 | `GET` | `/api/orders?email={email}` | 고객 |
| 주문 수정 (배송 전만) | `PUT` | `/api/orders/{id}` | 고객 |
| 주문 취소 (배송 전만) | `DELETE` | `/api/orders/{id}` | 고객 |
| 주문 검색·페이징 | `GET` | `/api/admin/orders` | 관리자 |
| 배송 상태 변경 | `PUT` | `/api/admin/orders/{id}/status` | 관리자 |

### 관리자 주문 검색 파라미터
모든 조건은 선택이며, 함께 쓰면 AND로 조합됩니다. 조건을 모두 비우면 전체 주문을 최신순으로 조회합니다.

| 파라미터 | 설명 | 예시 |
|---|---|---|
| `deliveryDate` | 배송일(배송 그룹) | `2026-12-01` |
| `productName` | 주문 당시 상품명 일부 (대소문자 무시, `%`·`_`는 글자 그대로 검색) | `colombia` |
| `startDate`, `endDate` | 주문일 기간 (끝 날짜 당일 포함) | `2026-11-01` ~ `2026-11-30` |
| `status` | `ORDERED` / `SHIPPED` / `CANCELED` | `ORDERED` |
| `page`, `size` | 페이지(0부터), 크기(기본 10, 최대 100) | `page=0&size=10` |
| `sort` | `id`·`createdAt`·`deliveryDate` 중 하나 | `id,desc` |

```json
{ "content": [ ... ], "page": 0, "size": 10, "totalElements": 42, "totalPages": 5 }
```

### 요청·응답 예시 — 주문 생성
```http
POST /api/orders
Content-Type: application/json

{
  "email": "customer@example.com",
  "address": "서울시 강남구 ...",
  "postcode": "06236",
  "items": [
    { "productId": 1, "quantity": 2 },
    { "productId": 3, "quantity": 1 }
  ]
}
```
```json
{
  "orderId": 12,
  "email": "customer@example.com",
  "address": "서울시 강남구 ...",
  "postcode": "06236",
  "deliveryDate": "2026-12-01",
  "status": "ORDERED",
  "totalPrice": 17000,
  "items": [
    { "productId": 1, "name": "Columbia Nariñó", "price": 5000, "quantity": 2 },
    { "productId": 3, "name": "Ethiopia Yirgacheffe", "price": 7000, "quantity": 1 }
  ]
}
```

> 서버 실행 후 `http://localhost:8080/swagger-ui/index.html`에서 전체 명세를 확인하고 직접 호출할 수 있습니다.

### API 문서 작성 규칙 (Swagger)
- 문서 제목·설명·버전은 `global/config/OpenApiConfig`에서 관리합니다.
- Controller 클래스에 `@Tag`로 그룹을 구분합니다: `상품` · `주문` · `관리자 주문`
- 각 API 메서드에 `@Operation`으로 한 줄 요약을 작성합니다.

---

## 🚨 예외 처리 정책

`@RestControllerAdvice` 기반 `GlobalExceptionHandler`에서 예외를 일괄 처리하고, 모든 에러를 같은 형식으로 응답합니다.

```json
{
  "status": 409,
  "code": "ORDER_ALREADY_SHIPPED",
  "message": "이미 배송된 주문은 수정·취소할 수 없습니다."
}
```

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT_VALUE` | 입력값 검증 실패 (이메일 형식, 수량 1 ~ 999 밖·병합 후 999 초과, 설명 2000자 초과, 허용하지 않은 정렬 항목, 주문일 시작 > 끝 등) |
| 404 | `PRODUCT_NOT_FOUND` | 없는 상품 |
| 404 | `ORDER_NOT_FOUND` | 없는 주문 |
| 404 | `RESOURCE_NOT_FOUND` | 없는 주소 |
| 405 | `METHOD_NOT_ALLOWED` | 지원하지 않는 HTTP 메서드 |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | 지원하지 않는 Content-Type |
| 409 | `ORDER_ALREADY_SHIPPED` | 이미 배송된 주문의 수정·취소 |
| 409 | `ORDER_ALREADY_CANCELED` | 이미 취소된 주문의 수정·취소·배송 처리 |
| 409 | `INVALID_ORDER_STATUS_TRANSITION` | 허용되지 않는 상태 변경 |
| 500 | `INTERNAL_SERVER_ERROR` | 예상하지 못한 예외 (내부 정보는 응답에 노출하지 않음) |

---

## 🧪 테스트

```bash
cd backend
./gradlew test
```

| 종류 | 테스트 클래스 | 검증 내용 |
|---|---|---|
| 단위 (순수 자바) | `DeliveryPolicyTest` | 오후 2시 마감 경계값 (13:59:59 / 14:00:00, 날짜·월 경계) — `@ParameterizedTest` |
| 단위 (도메인) | `OrderTest`, `OrderStatusChangeTest` | 같은 상품 수량 합산·수량 범위(1 ~ 999), 상품 정보 스냅샷, 상태 변경 규칙 |
| 단위 (Mockito) | `OrderServiceTest`, `ProductServiceTest` | 주문 병합과 알림 이벤트 종류(새 주문/병합), 동시 수정·삭제 (DB 없이 Repository Mock) |
| 단위 | `SlackOrderNotifierTest` | 알림 메시지 형식, URL이 없거나 Slack 호출이 실패해도 예외 없음 |
| 통합 (MockMvc) | `ProductControllerTest`, `OrderControllerTest`, `AdminOrderControllerTest` | API 요청·응답, 400·404·409, 검색·페이징·경계값 |
| 통합 | `GlobalExceptionHandlerTest` | 공통 에러 응답 형식 |

- 테스트는 `test` 프로필(별도 메모리 DB)로 실행되어 개발용 초기 데이터(`BaseInitData`)와 섞이지 않습니다. 통합 테스트에는 `@ActiveProfiles("test")`를 붙입니다.
- 테스트 메서드 97개 (파라미터 테스트 케이스는 따로 셈)
- PR마다 GitHub Actions가 백엔드 테스트를 자동 실행합니다.

### Postman 통합 시나리오 (#94)
전체 API를 실제 사용 흐름대로 확인하는 컬렉션입니다. **요청 36개 · 검증 82개**, 7개 폴더로 되어 있습니다.

| 폴더 | 확인 내용 |
|---|---|
| 1. 상품 | 목록 · 등록(201, Location) · 단건 조회(설명 줄바꿈 유지) · 수정 · 가격 0 → 400 · 없는 상품 404 |
| 2. 주문 생성·병합 | 2시 마감 기준 배송일 · 같은 이메일 재주문 → 병합(수량 합산 · 최신 주소 · 합계) · 잘못된 입력 400 · 없는 상품 404 |
| 3. 내 주문 | 이메일로 조회 · 주소·수량 수정 · 수량 0 / 주문에 없는 상품 → 400 · 없는 주문 404 |
| 4. 관리자 | 검색(상품명·페이지 응답 형식) · 허용 안 된 정렬 400 · 배송 완료 · 배송 후 수정·취소 409 |
| 5. 주문 취소 | 허용되지 않는 상태 변경 409 · 취소 → `CANCELED` · 다시 취소 409 · 취소된 주문 배송 완료 409 |
| 6. 주문된 상품 삭제 | 삭제 204 · 삭제 후 조회 404 · 과거 주문은 주문 당시 이름·가격 유지 · 삭제된 상품 주문 404 |
| 7. 조회 전용 | 상품 목록·단건·404 · 관리자 주문 목록 (GET만, 배포 서버 점검용) |

- 에러 응답은 HTTP 상태와 함께 `code`까지 확인합니다.
- 상품 id·가격은 1-1 응답에서 읽어 쓰고, 실행할 때마다 새 이메일을 만들어 여러 번 실행해도 결과가 섞이지 않습니다.
- ⚠️ 1~6번 폴더는 데이터를 바꾸고 Slack 알림을 보내므로 **로컬(dev) 서버 전용**입니다. 배포 서버에서는 7번 폴더만 실행합니다.

---

## 📁 패키지 구조

```
backend/src/main/java/com/team4/sogogi/
├── global/
│   ├── common/          # BaseTimeEntity(생성·수정 시각), PageResponse(페이지 응답)
│   ├── config/          # OpenApiConfig (Swagger), AsyncConfig (@Async), CorsConfig (배포 프론트 주소 허용)
│   ├── exception/       # GlobalExceptionHandler, ErrorCode, BusinessException, ApiErrorResponse
│   └── initData/        # BaseInitData (dev·prod 프로필 초기 상품 4종, 이미 있으면 넣지 않음)
├── product/
│   ├── controller/  service/  repository/  dto/
│   └── domain/          # Product
└── order/
    ├── controller/      # OrderController(고객), AdminOrderController(관리자)
    ├── service/         # OrderService
    ├── repository/      # OrderRepository, OrderItemRepository, OrderSpecifications(검색 조건)
    ├── domain/          # Order, OrderItem(상품 정보 스냅샷), OrderStatus, DeliveryPolicy
    ├── event/           # OrderChangedEvent, SlackOrderNotifier (커밋 후 Slack 알림)
    └── dto/

frontend/src/
├── api/                 # axios 인스턴스(client.js), productApi, orderApi
├── components/
│   ├── layout/          # CustomerLayout, AdminLayout (고객·관리자 메뉴 분리)
│   ├── admin/           # ProductFormModal, ConfirmDialog, Pagination
│   ├── Modal.css        # 모든 모달 공통 스타일
│   └── ...              # ProductList, ProductDetailModal, CartSummary, OrderForm, OrderEditModal
├── pages/
│   ├── customer/        # ProductsPage(주문하기), OrdersPage(내 주문)
│   └── admin/           # AdminProductsPage, AdminOrdersPage
├── constants/           # order.js (최대 주문 수량 999, 백엔드와 같은 값)
└── utils/               # productImage (상품 id → 일러스트)
```

---

## 👥 팀 구성 및 역할

| 담당 | 이름 | GitHub | 담당 영역 | 백엔드 | 프론트엔드·기타 |
|---|---|---|---|---|---|
| **A** | 서문준 | [@smj0617](https://github.com/smj0617) | **상품 · 관리자 · 검색** | Spring 초기 세팅, Entity, 공통 예외 처리, Swagger, 상품 CRUD·상세설명, 배송 상태 변경, 주문 검색·페이지네이션, Slack 알림 후속(병합 알림·타임아웃), Railway·Vercel 배포 | 관리자 상품 관리·주문 관리 화면, 상품 상세 모달·모달 공통 스타일 |
| **B** | 김조이 | [@zoek1211](https://github.com/zoek1211) | **주문 · 화면 · 디자인 · CI** | 주문 생성 DTO·API, 초기 데이터(`BaseInitData`) | 고객 상품 목록·장바구니·주문 폼, 레이아웃 분리, 전체 디자인 · CI(백엔드·프론트), CODEOWNERS, Postman 통합 시나리오 |
| **C** | 문승환 | [@tmdghks-dev](https://github.com/tmdghks-dev) | **고객 주문 · 테스트 · 알림** | 내 주문 조회, 주문 수정·취소, 주문 병합 단위 테스트(Mockito), 주문 Slack 알림(이벤트·비동기) | React 초기 세팅, 공통 레이아웃·axios, 고객 주문 조회·수정·취소 화면, 커스텀 도메인·HTTPS |
| **D** | 우경빈 | [@bin0421](https://github.com/bin0421) | **비즈니스 규칙 · 데이터 무결성** | `DeliveryPolicy`(2시 마감·한국 시각)와 경계값 테스트, 이메일 병합, 관리자 주문 목록 API, 예외 처리 보완, 수량 상한·금액 오버플로 방지, 주문 항목 상품 스냅샷 | 주문 수정 수량 안내, 장바구니 수량 직접 입력 |

---

## 🤝 협업 방식

### 작업 흐름
```
이슈 생성(WBS 번호) → feature/* 브랜치 → PR (템플릿 · Closes #이슈)
  → CI 자동 실행 → 리뷰 · 승인 1명 이상 → Squash and merge → 브랜치 삭제
```

| 장치 | 내용 |
|---|---|
| **브랜치 보호** | `main`·`dev`에 Ruleset 적용: PR + 승인 1명 필수, 새 커밋이 올라오면 기존 승인 무효화, admin도 예외 없음 |
| **CODEOWNERS** | PR 작성자를 뺀 팀원 전원에게 리뷰 요청이 자동으로 감 |
| **CI** | 백엔드: `./gradlew test` · 프론트: `npm ci → lint → build` (바뀐 쪽만 실행) |
| **Squash and merge** | `dev` 이력을 PR당 커밋 1개로 유지 |
| **머지 순서 조율** | 같은 파일을 고치는 PR은 순서를 합의해 충돌을 줄임 (예: 검색·페이지네이션 #75 → 디자인 #76) |

### 브랜치 전략
```
main      ← 최종 발표용 (직접 push 금지)
 └─ dev   ← 기능 통합 (직접 push 금지)
     ├─ feature/*   기능
     ├─ fix/*       버그 수정
     └─ chore/*     설정·CI
```

### 커밋 컨벤션
| 타입 | 설명 | 예시 |
|---|---|---|
| `feat` | 새 기능 | `feat: 주문 생성 API 구현` |
| `fix` | 버그 수정 | `fix: 주문 수정 시 수량 최소 1개 안내 문구 추가` |
| `refactor` | 리팩터링 | `refactor: 주문 병합 로직 Service로 분리` |
| `test` | 테스트 | `test: DeliveryPolicy 오후 2시 마감 경계값 테스트 추가` |
| `docs` | 문서 | `docs: README 팀원 정보와 실행 방법 추가` |
| `style` | 화면 디자인 | `style: 화면 디자인 개선 및 상품 이미지 추가` |
| `chore` | 설정·빌드 | `chore: 프론트엔드 CI 워크플로우 추가` |

### 회의
- **데일리 스크럼:** 매일 오전에 컨디션·오늘 할 일을, 오후에 한 일·막힌 점 등을 공유
- **WTL:** 매주 금요일, 개인별 준비 현황·액션 플랜·회고 등을 작성

---

## 🔥 트러블슈팅

프로젝트 전체(11/26 ~ 12/1)에서 가장 중요했던 7가지입니다. (백엔드 4 · 프론트엔드 2 · 배포 1)

<details>
<summary><b>1. 서버 시간대가 UTC면 오후 2시 마감과 주문일 검색이 틀어짐</b> (#42, #44, #91)</summary>

- **문제**: 배송 그룹을 나누는 오후 2시 마감과 관리자 "주문일" 검색이 서버 환경에 따라 다르게 동작할 수 있었다.
- **원인**: `LocalDateTime.now()`와 `createdAt`은 서버(JVM) 시간대를 따른다. 배포 서버(Railway)와 CI(우분투)는 UTC라서, 한국 오후 2시가 오전 5시로 계산되고 한국 시간 12/1 08:00 주문이 `createdAt` 11/30 23:00으로 저장되어 "주문일 12/1" 검색에서 빠진다.
- **해결**: ① `DeliveryPolicy`가 한국 시각(`Asia/Seoul`) 기준으로 배송일을 계산하도록 하고, 시각을 인자로 받는 순수 로직으로 분리해 DB 없이 **경계값 테스트**(`13:59:59.999999999` → 당일, `14:00:00` → 다음 날, 월말·연말·윤년)로 검증했다. ② 애플리케이션 기본 시간대를 `Asia/Seoul`로 고정하고, `main()`을 거치지 않는 테스트 JVM에도 `-Duser.timezone=Asia/Seoul`을 지정했다.
</details>

<details>
<summary><b>2. 주문된 상품을 삭제할 수 없음 → 주문 항목에 상품 정보 스냅샷</b> (#43 → #88)</summary>

- **문제**: 관리자가 한 번이라도 주문된 상품을 삭제하면 500이 났다. 또 상품 이름을 바꾸면 과거 주문의 상품명까지 바뀌었다.
- **원인**: `order_item.product_id`가 상품을 외래키로 참조하고, 주문 내역의 상품명을 상품 테이블에서 실시간으로 읽었다.
- **1차 해결 (#43)**: 삭제 전에 주문 이력을 확인해 409로 막았다. 하지만 단종 상품을 목록에서 내릴 방법이 없었다.
- **최종 해결 (#88)**: 주문 항목에 **주문 당시 상품 id·이름·가격을 값으로 저장**하고 외래키를 없앴다. 이제 주문된 상품도 삭제할 수 있고, 과거 주문은 주문 당시 정보 그대로 보인다. `ON DELETE SET NULL` 대신 외래키를 없앤 이유는 상품 id가 사라지면 주문 수정과 상품 이미지가 깨지기 때문이다.
</details>

<details>
<summary><b>3. 페이징 + 컬렉션 fetch join → 메모리 페이징 / N+1</b> (#75)</summary>

- **문제**: 관리자 주문 목록에 페이지네이션을 붙이면서 주문마다 항목·상품을 따로 조회하는 N+1을 피해야 했다.
- **원인**: 컬렉션(`orderItems`) fetch join에 페이징을 걸면 Hibernate가 **전체 주문을 메모리로 읽은 뒤 자른다.** fetch join을 빼면 N+1이 생긴다.
- **해결**: ① `findAll(spec, pageable)`로 이번 페이지의 주문 id와 전체 개수만 조회 → ② `@EntityGraph`를 단 `findWithItemsByIdIn(ids)`로 항목·상품을 한 번에 조회. 주문 수와 상관없이 요청당 SQL 3개. 상품명 검색은 JOIN 대신 **`EXISTS` 서브쿼리**로 같은 주문이 중복되거나 전체 개수가 틀어지지 않게 했다.
</details>

<details>
<summary><b>4. Slack이 응답하지 않으면 알림 스레드가 멈춤</b> (#85 → #89)</summary>

- **문제**: 주문 알림을 비동기로 보내도록 만든 뒤 리뷰에서, Slack이 응답하지 않으면 알림이 하나도 나가지 않고 장애가 난 줄도 모를 수 있다는 점을 찾았다. 기존 주문에 합쳐진 주문도 "새 주문"으로 두 번 알려, 운영자가 금액을 이중으로 셀 수 있었다.
- **원인**: `RestClient.create()`에는 연결·응답 타임아웃이 없고, `@Async`는 기본 실행기(스레드 8개, 대기열 무제한)에서 돈다. Slack이 응답하지 않으면 스레드 8개가 모두 멈추고 이후 작업은 쌓이기만 한다. 예외가 나지 않아 로그도 남지 않는다. 또 주문 생성은 병합 여부와 상관없이 항상 `CREATED` 이벤트를 발행했다.
- **해결**: 가짜 Slack 서버로 두 문제를 재현한 뒤, `RestClient`에 연결 2초·응답 3초 타임아웃을 지정하고 기존 주문에 합쳐질 때는 `UPDATED` 이벤트를 발행하도록 고쳤다. 알림은 커밋 후(`AFTER_COMMIT`) 별도 스레드에서 보내므로 Slack이 느리거나 실패해도 주문 응답에는 영향이 없다.
</details>

<details>
<summary><b>5. 주문 요청 중 장바구니를 바꾸면 주문 안 된 상품까지 사라짐</b> (#69)</summary>

- **문제**: 결제 요청 중에 상품을 담거나 수량 `+`를 누르면, 응답이 온 뒤 장바구니가 통째로 비워져 실제로 주문되지 않은 상품까지 사라졌다. (Slow 3G에서 재현)
- **원인**: 요청 중에는 결제하기 버튼만 꺼지고 담기·`+`/`-`/`x` 버튼은 계속 눌렸다. 응답이 오면 "주문한 것"이 아니라 "지금 장바구니 전체"를 비웠다.
- **해결**: 요청 상태(`ordering`)를 상위 페이지로 올려 상품 목록·장바구니·주문 폼을 요청 중에 모두 막았다. 결제하기를 여러 번 눌러도 주문은 한 번만 들어간다. 같은 PR에서 프론트 검사는 `trim()`한 값으로 하고 서버에는 원래 값을 보내 400이 나던 문제도, 한 번 다듬은 값으로 **검사와 전송을 모두** 하도록 고쳤다.
</details>

<details>
<summary><b>6. 실패하거나 늦게 온 응답 때문에 화면이 서버 상태와 어긋남</b> (#68, #73, #75)</summary>

- **문제**: 화면이 실제 서버 상태와 다르게 보이는 경우가 여러 곳에서 나왔다.
  - 고객이 주문을 조회한 뒤 관리자가 배송 완료로 바꾸면 고객의 수정·취소는 409로 실패하는데, 카드와 버튼은 계속 "배송 준비중"으로 남았다.
  - 저장 중에 모달 바깥을 누르면 모달이 닫혀, 이후 서버가 400·409를 돌려줘도 사용자는 저장된 줄 알았다.
  - 관리자 화면에서 배송일·페이지를 빠르게 바꾸면 늦게 도착한 이전 요청의 응답이 새 목록을 덮어썼다.
- **원인**: 성공했을 때만 목록을 갱신했고, "닫기" 버튼만 막고 배경 클릭은 막지 않았다. 비동기 요청은 보낸 순서대로 도착한다는 보장이 없다.
- **해결**: 실패하면 목록을 다시 불러와 실제 상태를 보여 주고 에러는 다이얼로그에 그대로 표시했다. 요청 중에는 배경 클릭으로 닫히지 않게 했고(공용 `ConfirmDialog`에도 적용), `useEffect`에 `ignore` 플래그를 두어 cleanup 이후 도착한 응답은 버렸다.
</details>

<details>
<summary><b>7. 로컬에서 되던 API 호출이 배포 환경에서는 동작하지 않음</b> (#90, #57)</summary>

- **문제**: 프론트(Vercel)와 백엔드(Railway)를 나눠 배포하면 로컬에서 잘 되던 `/api` 호출이 동작하지 않고, 관리자 화면 같은 하위 경로에서 새로고침하면 404가 나는 문제가 있었다.
- **원인**: 로컬의 `/api` 전달은 **Vite 개발 서버의 프록시**가 해 주던 일이라 배포 환경에는 없다. 프론트와 백엔드의 주소(출처)가 달라 CORS 허용이 필요하고, SPA 경로는 서버가 `index.html`을 돌려줘야 한다. 또 프론트가 HTTPS면 백엔드도 HTTPS여야 브라우저가 요청을 막지 않는다(Mixed Content).
- **해결**: 프론트는 `VITE_API_BASE_URL`로 백엔드 주소를 받고(비어 있으면 기존 프록시 사용), 백엔드는 `CORS_ALLOWED_ORIGINS`에 적힌 주소만 허용하는 `CorsConfig`를 추가했다(비어 있으면 아무 주소도 허용하지 않아 로컬에 영향 없음). `vercel.json`으로 모든 경로를 `index.html`로 보내고, 커스텀 도메인(`sogogi.tmdghks.dev` / `sogogi-api.tmdghks.dev`)은 양쪽 모두 HTTPS 인증서를 자동 발급받은 뒤 CORS 허용 주소에 추가했다.
</details>

---

## 💡 배운 점

- **규칙은 도메인에 모으고, 검증은 입구와 규칙 두 겹으로 둔다.** 2시 마감은 `DeliveryPolicy`, 상태 변경은 `Order.changeStatus()`에 모아 두니 API가 늘어나도 규칙이 한 곳에서 지켜지고 단위 테스트도 쉬웠다. 요청 검증(`@Max`)만으로는 병합처럼 요청을 거치지 않는 경로를 막지 못해, 수량 범위를 `OrderItem` 안에서도 검사하니 생성·병합·수정 어느 길로 와도 같은 규칙이 지켜졌다. (#84 → #86)
- **"지킬 데이터"와 "참조할 데이터"를 나눠 설계한다.** 처음에는 외래키로 상품을 참조해 주문된 상품을 지울 수 없었다. 주문 당시 상품명·가격을 주문 항목에 값으로 남기자, 상품은 자유롭게 바꾸거나 지워도 과거 주문은 그대로 지켜졌다. (#43 → #88)
- **로컬에서 된다고 배포에서도 되는 것은 아니다.** 같은 코드가 H2와 MySQL에서 이메일 대소문자를 다르게 비교했고(#50), 서버 시간대가 UTC면 마감과 주문일 검색이 어긋났고(#91), 배포 환경에는 Vite 프록시가 없었다(#90). 환경마다 달라지는 값(DB, 시간대, 주소)을 코드에서 명시하고 환경 변수로 분리해야 한다.
- **테스트는 "무엇을" 확인하는지가 중요하다.** HTTP 상태만 보던 테스트는 잘못된 에러 코드도 통과시켰다. Postman 시나리오에서도 409만 확인하던 요청이 의도한 상태 전이 오류가 아닌 다른 오류로 통과하고 있었다(#94). 응답 `code`, 경계값(13:59:59 / 14:00:00), 실행 시각·데이터에 흔들리지 않는 기대값까지 확인하도록 바꿨다.
- **화면의 비동기 상태는 성공 경로 밖까지 생각해야 한다.** 요청 중에 눌리는 버튼(#69), 실패 후 갱신되지 않는 목록, 저장 중에 닫히는 모달(#68), 늦게 도착한 이전 응답(#73, #75)처럼 버그는 대부분 "성공했을 때" 밖에서 나왔다. 요청 중·실패·순서 뒤바뀜을 각각 어떻게 보여 줄지 먼저 정하고, 실패하면 서버에서 다시 읽어 화면을 맞추는 쪽을 기본으로 삼았다.
- **화면 규칙은 공용 컴포넌트와 변수에 모은다.** 다크모드에서 글자가 배경에 묻힌 문제(#65)는 색을 CSS 변수로만 쓰기로 정하며 해결했고, 모달 닫힘 규칙은 공용 `ConfirmDialog`에 한 번 고쳐 고객·관리자 화면에 함께 적용됐다(#68). 고객·관리자 메뉴가 섞이던 레이아웃도 `CustomerLayout`·`AdminLayout`으로 나눠 정리했다(#74).
- **리뷰는 다음 PR로 이어질 때 완성된다.** 브랜치 보호와 CI가 빌드·테스트를 대신 확인해 주니 리뷰가 설계와 동작에 집중됐고, 그 결과 테스트가 놓친 에러 코드(#62 → #67), 멈출 수 있는 알림 스레드(#85 → #89), 병합으로 넘치는 수량(#84 → #86)을 찾았다. merge 뒤에 나온 지적도 흘려보내지 않고 이슈·후속 PR로 남기니 기능 동결 전까지 결함을 빠르게 줄일 수 있었다.

---

## 📅 일정

| 날짜 | 단계 | 주요 작업 |
|---|---|---|
| 11/26 (목) | 기획·설계 | 역할 분담, ERD·API 명세 확정, Spring·React 초기 세팅, 협업 규칙(브랜치 보호·CODEOWNERS) |
| 11/27 (금) | 개발 | 상품 CRUD, 주문 생성, 2시 마감 로직·경계값 테스트, 공통 예외 처리, 백엔드 CI |
| 11/30 (월) | 개발 | 이메일 병합, 주문 수정·취소, 배송 상태 변경, 고객·관리자 화면 연동, 프론트 CI, 검색·페이지네이션, 디자인 |
| 12/01 (화) | 개발 보완·마무리 | 버그 수정, 통합 테스트, **기능 동결**, README 정리 |
| 12/02 (수) | 발표 준비 | PPT·시연 준비 |
| 12/03 (목) | 제출·발표 | 최종 제출, 발표 |

---

## 🔥 심화 과제

> 상태: ⬜ 미진행 → 🟨 진행 중 → ✅ 완료 · 진행 안 함 = 일정상 하지 않기로 결정

| 분류 | 과제 | 상태 |
|---|---|---|
| 테스트 | 핵심 비즈니스 로직 단위 테스트 — 주문 병합 (JUnit·Mockito) | ✅ (#32, #72) |
| 테스트 | 경계 조건 테스트 — 13:59:59 / 14:00:00 배송 그룹 분리 | ✅ (#23, #44) |
| 데이터·조회 | 주문 검색 및 서버 사이드 페이지네이션 | ✅ (#55, #75) |
| 데이터·조회 | 관리자 통계 대시보드 (일별·월별 매출, Top 3) | 진행 안 함 |
| 인프라 | 클라우드 배포 (Railway + Vercel, MySQL) | ✅ (#54, #90) · [sogogi.tmdghks.dev](https://sogogi.tmdghks.dev) |
| 인프라 | 커스텀 도메인 연결 및 HTTPS | ✅ (#57) · `sogogi.tmdghks.dev` |
| 실시간 알림 | 관리자 실시간 주문 알림 (SSE) | 진행 안 함 |
| 실시간 알림 | 주문 완료 메신저 알림(Slack) 및 비동기 처리 | ✅ (#52, #85, #89) |

### 알고 있는 개선 과제
- 동시성: `Order`에 낙관적 락(`@Version`)이 없어 고객 수정과 관리자 상태 변경이 동시에 일어나면 나중 요청이 덮어쓸 수 있음
- 주문 수정에서 상품 빼기: 지금은 주문 취소 후 다시 주문해야 함
- 삭제된 상품의 수량 변경: 삭제된 상품이 든 배송 전 주문은 주문 수정으로 수량을 늘릴 수 있음 → 막을지 정책 결정 필요
- 고객 이메일이 Slack 알림에 그대로 표시됨 → 일부 가리기 검토

---

## 🚀 실행 방법

### 사전 준비
| 도구 | 버전 | 확인 |
|---|---|---|
| Java | 25 이상 | `java -version` |
| Node.js | LTS | `node -v` |

### 1. 저장소 가져오기
```bash
git clone https://github.com/prgrms-be-devcourse/NBE14-16-1-team4-sogogi.git
cd NBE14-16-1-team4-sogogi
git switch dev
```

### 2. 백엔드 실행 (http://localhost:8080)
```bash
cd backend
./gradlew bootRun
```
| 주소 | 설명 |
|---|---|
| `/swagger-ui/index.html` | API 문서 · 직접 호출 |
| `/h2-console` | DB 콘솔 (JDBC URL `jdbc:h2:mem:sogogi`, User `sa`, Password 없음) |

> 개발 환경은 메모리 DB(H2)라 서버를 끄면 데이터가 초기화됩니다. 서버를 켜면 원두 상품 4종이 자동으로 들어갑니다. (`BaseInitData`)

> **Slack 알림 (선택):** 환경 변수 `SLACK_WEBHOOK_URL`에 Incoming Webhook 주소를 넣으면 주문·수정·취소 알림이 갑니다. 비어 있으면 알림 없이 그대로 동작합니다. URL은 저장소에 커밋하지 않습니다.
> ```bash
> SLACK_WEBHOOK_URL=https://hooks.slack.com/services/... ./gradlew bootRun
> ```

### 3. 프론트엔드 실행 (http://localhost:5173)
새 터미널에서 실행합니다.
```bash
cd frontend
npm install
npm run dev
```
> `/api`로 시작하는 요청은 Vite 프록시가 백엔드(8080)로 전달합니다. 백엔드를 먼저 실행해 주세요.

### 4. 테스트
```bash
# 백엔드 테스트 (backend 폴더에서)
./gradlew test

# 프론트 검사·빌드 (frontend 폴더에서)
npm run lint
npm run build
```

**Postman 통합 시나리오** (백엔드를 로컬에서 실행한 상태에서)
1. Postman → Import → `docs/postman`의 두 파일
   - `sogogi.postman_collection.json` (컬렉션)
   - `sogogi-local.postman_environment.json` (`baseUrl = http://localhost:8080`)
2. 오른쪽 위 환경을 `sogogi-local`로 선택 → 컬렉션 **Run**

```bash
# 또는 Postman CLI로 실행 (저장소 루트에서)
postman collection run docs/postman/sogogi.postman_collection.json \
  --environment docs/postman/sogogi-local.postman_environment.json
```

### 5. 배포 환경 변수
| 위치 | 변수 | 설명 |
|---|---|---|
| Railway (백엔드) | `SPRING_PROFILES_ACTIVE` | `Dockerfile`에서 `prod`로 설정됨 (MySQL, `ddl-auto: update`) |
| Railway (백엔드) | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL 접속 정보 |
| Railway (백엔드) | `PORT` | Railway가 정해 주는 포트 (로컬은 8080) |
| Railway (백엔드) | `CORS_ALLOWED_ORIGINS` | 배포된 프론트 주소 (여러 개면 쉼표로 구분, 예: `https://sogogi.tmdghks.dev,https://nbe-14-16-1-team4-sogogi.vercel.app`) |
| Railway (백엔드) | `SLACK_WEBHOOK_URL` | Slack 알림 (선택) |
| Vercel (프론트) | `VITE_API_BASE_URL` | 백엔드 주소 (`https://sogogi-api.tmdghks.dev`). 로컬은 비워 두면 Vite 프록시 사용 |

| 구분 | 서비스 | 설정 |
|---|---|---|
| 백엔드 | Railway (Root Directory `backend`, `Dockerfile` 빌드, `prod` 프로필) | DB 변수는 `${{MySQL.MYSQLHOST}}` 등으로 MySQL 서비스 값을 참조 |
| 프론트엔드 | Vercel (Root Directory `frontend`, Vite) | `VITE_API_BASE_URL` (백엔드 주소, 끝에 `/` 없이) |

| 도메인 | Cloudflare DNS (`tmdghks.dev`의 서브도메인) | `sogogi` → Vercel, `sogogi-api` → Railway (CNAME, DNS 전용·프록시 끔) + Railway 확인용 TXT |

> 배포는 팀 조직의 fork([`team4-sogogi/NBE14-16-1-team4-sogogi`](https://github.com/team4-sogogi/NBE14-16-1-team4-sogogi))의 `dev` 브랜치와 연결되어 있습니다. 이 저장소의 `dev`에 머지한 뒤 fork에서 **Sync fork**를 눌러야 배포에 반영됩니다.
>
> 도메인은 팀원 개인 도메인(`tmdghks.dev`)의 서브도메인이라 추가 비용이 없고, DNS 변경·만료 관리는 문승환(@tmdghks-dev)이 담당합니다.
