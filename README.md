# VendingMachine-Pro

Java Swing 기반 **자판기 클라이언트(사용자/관리자 UI)**와 Spring Boot 기반 **웹 관리자 대시보드(`admin-web`)**가 하나의 MySQL 데이터베이스(`vending_machine`)를 공유하여 판매·재고·화폐·수금 이력을 관리하는 프로젝트입니다.

---

## 브랜치 구조

이 레포지토리는 컴포넌트별로 브랜치가 분리되어 있습니다.

| 브랜치 | 역할 | 주요 기술 스택 |
| :--- | :--- | :--- |
| **`main`** | 프로젝트 종합 안내 (`README.md`) | — |
| **`VendingMachine`** | 데스크톱 자판기 클라이언트 + 내장 관리자 UI + 암호화 소켓 전송 | Java Swing/AWT, JDBC (`mysql-connector`), AES-GCM, TCP Socket |
| **`admin-web`** | 웹 기반 관리자 대시보드 서버 | Spring Boot 3.4.5, Java 17, Maven, Spring Data JPA, Spring Security, Thymeleaf, MySQL |

```bash
# 데스크톱 자판기 클라이언트 확인
git checkout VendingMachine

# 웹 관리자 서버 확인
git checkout admin-web
```

---

## 주요 기능

### 1. 자판기 클라이언트 (`VendingMachine` 브랜치)
- **사용자 화면**: 8종 음료 선택·구매, 화폐 단위별(10/50/100/500/1000원) 투입 및 잔액 한도(7,000원) 제어, 거스름돈 반환
- **관리자 메뉴**: 음료 재고 보충, 음료명·가격 변경, 일/월 매출 및 DB 판매 이력 조회·정렬·검색, 최소 잔돈(5개) 유지 조건 기반 수금 처리
- **데이터 동기화 및 보안**: 멀티스레드 판매 기록 DB 저장, `AES/GCM/NoPadding` 암호화 JSON 소켓 전송, 환경변수 기반 DB/관리자 자격 증명 관리

### 2. 웹 관리자 대시보드 (`admin-web` 브랜치)
- **인증/인가**: Spring Security 기반 `/login` 폼 로그인 및 `/admin/**` 전체 경로 인증 보호, CSRF 자동 보호, POST `/logout` 지원
- **대시보드 (`/admin`)**: 전체 판매 이력·수금 이력·재고 현황·화폐 현황 실시간 조회
- **관리 작업**: 화폐 수금(`POST /admin/collect`), 음료 재고 추가(`POST /admin/inventory/add`), 화폐 보충(`POST /admin/coin/add`)

---

## 사전 준비 및 실행 방법

### 1. MySQL 데이터베이스 준비
`vending_machine` 데이터베이스와 아래 4개 테이블을 생성해야 합니다(`admin-web`은 `ddl-auto=none`이며, `VendingMachine`은 `inventory` ID `1~8`의 초기 데이터를 필요로 합니다).
- `inventory` (`id`, `beverage_name`, `price`, `quantity`)
- `sales` (`id`, `inventory_id`, `beverage_name`, `price`, `timestamp`)
- `coin` (`denomination`, `quantity`) — 초기 단위: `10`, `50`, `100`, `500`, `1000`
- `collect_history` (`id`, `denomination`, `amount`, `collected_at`)

### 2. 웹 관리자 서버 실행 (`admin-web`)
```bash
git checkout admin-web
# .env.example 참고하여 환경변수 설정
export DB_URL="jdbc:mysql://localhost:3306/vending_machine?serverTimezone=Asia/Seoul&sslMode=REQUIRED"
export DB_USER="vending_app"
export DB_PASSWORD="<strong-db-password>"
export ADMIN_USERNAME="admin"
export ADMIN_PASSWORD="<strong-admin-password>"

./mvnw spring-boot:run
```
접속 주소: `http://localhost:8080/login`

### 3. 자판기 클라이언트 실행 (`VendingMachine`)
```bash
git checkout VendingMachine
# .env.example 참고하여 환경변수 설정
export VENDING_DB_URL="jdbc:mysql://localhost:3306/vending_machine?serverTimezone=Asia/Seoul&sslMode=REQUIRED"
export VENDING_DB_USER="vending_app"
export VENDING_DB_PASSWORD="<strong-db-password>"
export VENDING_ADMIN_PASSWORD="<strong-admin-password>"
export VENDING_AES_KEY="$(openssl rand -base64 32)"
```
IntelliJ IDEA(또는 `javac`/`java`)에서 최신 `mysql-connector-j` JAR를 클래스패스에 추가한 뒤 `src/VendingMachine.java`의 `main` 메서드를 실행합니다.

---

## 보안 참고 사항
- 모든 DB 계정, 관리자 비밀번호, AES 암호화 키는 소스 코드에 하드코딩하지 않고 환경변수로 주입합니다(각 브랜치의 `.env.example` 참고).
- MySQL 연결에는 `root` 계정 대신 `vending_machine` 전용 최소 권한 계정을 생성하여 사용하세요.
- `VendingMachine`의 TCP 소켓 전송(`VENDING_SERVER_HOST:VENDING_SERVER_PORT`)은 선택적 텔레메트리 기능이며, 별도 수신 서버를 운영할 경우 TLS 적용을 권장합니다.
