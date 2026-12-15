# VendingMachine-Pro

Java Swing 기반 **자판기 클라이언트(사용자/관리자 UI)**와 Spring Boot 기반 **웹 관리자 대시보드(`admin-web`)**가 하나의 MySQL 데이터베이스(`vending_machine`)를 공유하여 판매·재고·화폐·수금 이력을 관리하는 프로젝트입니다.

---

## 시스템 아키텍처

```mermaid
flowchart LR
    Swing["Java Swing 자판기 클라이언트\n(VendingMachine 브랜치)"] -->|JDBC / SQL| MySQL[("MySQL\nvending_machine")]
    Web["Spring Boot 웹 관리자 서버\n(admin-web 브랜치)"] -->|Spring Data JPA| MySQL
    Swing -.->|"AES-GCM 암호화 JSON\n(선택적 TCP 텔레메트리)"| Socket["Telemetry Receiver\n(VENDING_SERVER_HOST:PORT)"]
```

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
- **데이터 동기화 및 보안**: 멀티스레드 판매 기록 DB 저장, `AES/GCM/NoPadding` 암호화 JSON 비동기 소켓 전송, 환경변수 기반 DB/관리자 자격 증명 관리

### 2. 웹 관리자 대시보드 (`admin-web` 브랜치)
- **인증/인가**: Spring Security 기반 `/login` 폼 로그인, `/admin/**` 및 기본 거부(`.anyRequest().authenticated()`) 인증 보호, CSRF 자동 보호, POST `/logout` 지원
- **대시보드 (`/admin`)**: 전체 판매 이력·수금 이력·재고 현황·화폐 현황 실시간 조회
- **관리 작업**: 화폐 수금(`POST /admin/collect`), 음료 재고 추가(`POST /admin/inventory/add`), 화폐 보충(`POST /admin/coin/add`)

---

## 사전 준비 및 환경변수

### 1. MySQL 데이터베이스 준비
`vending_machine` 데이터베이스와 아래 4개 테이블을 생성해야 합니다(`admin-web`은 `ddl-auto=none`이며, `VendingMachine`은 `inventory` ID `1~8` 초기 데이터를 필요로 합니다).
- `inventory` (`id`, `beverage_name`, `price`, `quantity`)
- `sales` (`id`, `inventory_id`, `beverage_name`, `price`, `timestamp`)
- `coin` (`denomination`, `quantity`) — 초기 단위: `10`, `50`, `100`, `500`, `1000`
- `collect_history` (`id`, `denomination`, `amount`, `collected_at`)

### 2. `admin-web` 브랜치 환경변수 (`.env.example`)
| 변수명 | 설명 | 기본값 / 비고 |
| :--- | :--- | :--- |
| `DB_URL` | MySQL JDBC URL | `jdbc:mysql://localhost:3306/vending_machine?serverTimezone=Asia/Seoul&sslMode=REQUIRED` *(로컬 비SSL 시 `sslMode=DISABLED`)* |
| `DB_USER` | DB 계정 | `vending_app` |
| `DB_PASSWORD` | DB 비밀번호 | **필수** |
| `ADMIN_USERNAME` | 웹 관리자 아이디 | `admin` |
| `ADMIN_PASSWORD` | 웹 관리자 비밀번호 | **필수** |
| `SESSION_COOKIE_SECURE` | HTTPS 운영 시 쿠키 `Secure` 플래그 | `false` |

### 3. `VendingMachine` 브랜치 환경변수 (`.env.example`)
| 변수명 | 설명 | 기본값 / 비고 |
| :--- | :--- | :--- |
| `VENDING_DB_URL` | MySQL JDBC URL | `jdbc:mysql://localhost:3306/vending_machine?serverTimezone=Asia/Seoul&sslMode=REQUIRED` |
| `VENDING_DB_USER` | DB 계정 | `vending_app` |
| `VENDING_DB_PASSWORD` | DB 비밀번호 | **필수** |
| `VENDING_ADMIN_PASSWORD` | 데스크톱 관리자 메뉴 비밀번호 | **필수** |
| `VENDING_AES_KEY` | Base64 인코딩 16/24/32바이트 AES 키 (`openssl rand -base64 32`) | **필수** |
| `VENDING_SERVER_HOST` / `PORT` | 선택적 텔레메트리 소켓 수신 주소 | `127.0.0.1` / `9999` |

---

## 실행 방법

### 웹 관리자 서버 (`admin-web`)
```bash
git checkout admin-web
export DB_USER="vending_app"
export DB_PASSWORD="<strong-db-password>"
export ADMIN_USERNAME="admin"
export ADMIN_PASSWORD="<strong-admin-password>"
./mvnw spring-boot:run
```
접속 주소: `http://localhost:8080/login`

### 자판기 클라이언트 (`VendingMachine`)
```bash
git checkout VendingMachine
export VENDING_DB_USER="vending_app"
export VENDING_DB_PASSWORD="<strong-db-password>"
export VENDING_ADMIN_PASSWORD="<strong-admin-password>"
export VENDING_AES_KEY="$(openssl rand -base64 32)"
```
IntelliJ IDEA(또는 `javac`/`java`)에서 최신 `mysql-connector-j` JAR를 클래스패스에 추가한 뒤 `src/VendingMachine.java`의 `main` 메서드를 실행합니다.

---

## 보안 강화 내역
- **접근 제어**: `SecurityConfig`의 `/admin` 단일 경로 인증 우회 취약점을 `/admin/**` + 기본 거부 정책으로 수정하고 로그아웃 폼 추가
- **시크릿·암호화**: 하드코딩 DB/관리자 비밀번호·개인정보·고정 AES-ECB 키를 전면 제거하고 환경변수 주입, 상수시간 비밀번호 비교(`MessageDigest.isEqual`), `AES/GCM/NoPadding` + 랜덤 12B IV 적용
- **안정성·입력 검증**: JSON 이스케이프(JSON Injection 방어), JDBC 리소스 누수 수정, 음수 수금·재고 및 정수 오버플로우(`Math.addExact`) 차단
