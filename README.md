# TicketPlay

대규모 트래픽(대기열, 좌석 선점, 결제)을 가정한 티켓 예매 서비스 포트폴리오 프로젝트입니다.
Spring Boot + JWT/Redis 기반 로그인, 좌석 선점 동시성 제어, 토스페이먼츠 결제 연동, k6 부하테스트,
Prometheus/Grafana 모니터링까지 백엔드 실무에서 마주치는 문제들을 직접 구현하고 검증한 기록입니다.

## 이 저장소에 대해

**이 저장소는 포트폴리오 열람 목적으로 공개되었습니다.**
[LICENSE](./LICENSE)에 따라 **CC BY-NC-ND 4.0**(저작자표시-비영리-변경금지) 라이선스로 배포됩니다.

- 저작자 표시(BY): 사용 시 출처(저작자)를 표시해야 합니다.
- 비영리(NC): 상업적 목적으로 사용할 수 없습니다.
- 변경 금지(ND): 원본을 변형·수정한 2차적 저작물을 작성하거나 배포할 수 없습니다.

즉, 코드를 읽고 참고하는 것은 자유롭지만 복제하여 자신의 프로젝트/서비스로 재배포하거나
상업적으로 이용하는 것은 허용되지 않습니다. (요약이며 법적 효력은 없습니다. 정확한 조건은
[LICENSE](./LICENSE) 원문을 따릅니다.)

또한 이 저장소는 `.env` 파일 없이는 실행되지 않도록 구성되어 있습니다. DB/Redis 비밀번호, 결제 API
키 등은 코드에 포함되어 있지 않으며, 아래 실행 방법에 따라 직접 채워 넣어야 합니다.

## 화면 미리보기 — 로그인부터 결제까지

회원가입 → 로그인 → 공연 상세 → 대기열 등록 → 좌석 선점 → 결제까지, 실제 실행 화면으로
전체 예매 플로우를 확인할 수 있습니다.

| | |
|---|---|
| ![로그인](./docs/images/screens/01-login.jpg) **로그인** | ![메인 홈](./docs/images/screens/02-home.jpg) **메인 홈 (로그인 후)** |
| ![공연 상세](./docs/images/screens/03-detail.jpg) **공연 상세** | ![대기열](./docs/images/screens/04-waiting-queue.jpg) **대기열 등록 · 실시간 폴링** |
| ![좌석 선택](./docs/images/screens/05-seat-select.jpg) **좌석 선점** | ![예매 정보 확인](./docs/images/screens/06-order-summary.jpg) **예매 정보 확인** |
| ![결제자 정보](./docs/images/screens/07-payment-info.jpg) **결제자 정보 입력** | ![결제수단 선택](./docs/images/screens/08-payment-method.jpg) **결제수단 선택 (토스페이먼츠 위젯 연동)** |

## 기술 스택

- Backend: Spring Boot 4, Spring Security, Spring Data JPA, QueryDSL, Flyway
- Auth: JWT (RSA 서명), Redis 기반 세션/대기열 관리 (Sentinel 구성)
- Payment: 토스페이먼츠(Toss Payments) 결제 연동
- Infra: Docker Compose (MariaDB, Redis Sentinel, Prometheus, Grafana, mysqld/redis exporter)
- 부하테스트: k6 (대기열/좌석선점/결제 API 대상)

## 실행 방법

1. 환경변수 파일 생성

   ```bash
   cp .env.example .env
   # .env를 열어 DB/Redis 비밀번호, 토스페이먼츠 테스트 키 등을 채워 넣습니다.
   ```

2. 전체 스택 기동 (MariaDB, Redis, 모니터링 포함)

   ```bash
   ./gradlew bootJar -x test
   docker compose up -d --build
   ```

3. 애플리케이션 접속: `http://localhost:8080`
   Grafana 대시보드: `http://localhost:3000` (계정은 `.env`에 설정한 값)

JWT 서명용 RSA 키는 최초 실행 시 `src/main/resources/keys/`에 자동 생성됩니다
(별도로 키를 만들어 커밋할 필요가 없습니다).

## 부하테스트

k6 스크립트와 실행 방법은 [k6/README.md](./k6/README.md)를 참고해 주세요.

## 성능 테스트 결과 — 티켓 오픈 breakpoint 테스트

로그인 → 대기열 등록 → 폴링 → 좌석 선점 → 결제 확정까지 이어지는 전체 플로우를 대상으로,
VU(가상유저)를 0 → 100 → 300 → 3,000까지 약 10분에 걸쳐 점진적으로 늘리며 시스템이 실제로
무너지는 지점을 찾는 breakpoint 테스트입니다.

테스트 도중 **HikariCP 커넥션 풀 고갈** 문제를 발견해 원인(`RegistrationService`의 불필요한
`@Transactional`)을 제거했고, 수정 전/후로 같은 조건에서 재측정한 결과입니다.

### HikariCP 커넥션 풀 — 수정 전/후

| 지표 | 수정 전 | 수정 후 |
|---|---|---|
| pending(대기 커넥션) 최대값 | 188 | **0** |
| pending 지속 시간 | 약 5분간 175건 유지 | 테스트 전체 631초 동안 단 한 번도 0을 벗어나지 않음 |
| active 커넥션 평균 (풀 10개 중) | 5.85 | 0.64 |

### 응답시간 (http_req_duration, p95 기준)

| 엔드포인트 | 수정 전 | 수정 후 |
|---|---|---|
| registerQueue (대기열 등록) | 2,175ms | 516ms |
| pollStatus (순번 조회) | 4,138ms | 729ms |
| checkActive (입장 가능 여부) | 2,989ms | 691ms |
| claimSeat (좌석 선점) | 2,108ms | 427ms |
| confirmPayment (결제 확정) | 3,606ms | 2,400ms |

### 처리량 / 대기열 전환

| 지표 | 수정 전 | 수정 후 |
|---|---|---|
| 총 요청 수 | 426,544건 | **602,776건 (+41%)** |
| 평균 req/s | 677 | 955 |
| 피크 req/s | 1,291 | 1,844 |
| registerQueue 실패(400) | 3건 | 0건 |
| 대기열 → 입장 전환(flow_promoted) | 1,902건 (이론상 최대 2,100 대비 90.6%) | 2,042건 (97.2%) |
| 사후 threshold (`flow_promoted>=1,995`) | FAIL | **PASS** |

전체 631초 동안 **HTTP 요청 실패율 0%, 결제/좌석선점 성공률 100%** 를 유지하며 VU 3,000까지
정상 처리했습니다. (원본 raw 결과: [`k6/results/`](./k6/results) — 대용량이라 git에는 포함하지
않았습니다.)

![Grafana 대시보드 — VU 램프업 구간 JVM/HikariCP/MariaDB/Redis 지표](./docs/images/grafana-breakpoint-dashboard.png)
