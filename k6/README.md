# 티켓플레이 k6 성능 테스트

포트폴리오용 개인 프로젝트 티켓플레이의 성능 테스트 스크립트 모음입니다. k6로 과부하 상황을 인위적으로
재현해 대기열/좌석선점/결제 API의 처리량과 응답시간을 측정하고, 그 결과를 포트폴리오 자료로 남기는 것이
목적입니다. 실사용 트래픽이 없는 개인 프로젝트라 "대기열 도입의 필요성"을 정량 증명하는 비교 실험 등은
범위에서 제외했습니다.

## 사전 준비

### 1. k6 설치

```bash
winget install k6
```

### 2. 백엔드 서버 기동

`docker-compose.yml` 기준으로 MariaDB, Redis Sentinel, Spring Boot 앱을 기동합니다.

```bash
docker compose up -d
```

SQL/코드를 수정한 경우, jar부터 다시 빌드한 뒤 이미지를 재생성해야 반영됩니다.

```bash
./gradlew bootJar -x test
docker compose up -d --build ticketplay-app
```

### 3. 환경변수

`k6/lib/config.js`가 아래 값들을 `--env`로 주입받습니다. 기본값은 로컬 개발 환경 기준입니다.

| 변수 | 기본값 | 설명 |
|---|---|---|
| `BASE_URL` | `http://localhost:8080` | 테스트 대상 서버 |
| `TEST_USER_PW` | `1234` | 시드 테스트 계정 공용 비밀번호 |
| `TEST_USER_POOL_START` | `1` | 테스트 계정 풀 시작 번호 (user01) |
| `TEST_USER_POOL_END` | `3000` | 테스트 계정 풀 끝 번호 (user3000) |
| `TOSS_TEST_SECRET_KEY` | (없음) | 결제 성공 흐름을 실제로 검증할 때만 필요 (아래 "결제 확정 테스트 제약" 참고) |

테스트 계정(`user01`~`user3000`, 비밀번호 `1234`)은 `src/main/resources/db/migration/local/R__initData.sql`에
시딩되어 있습니다. `user06`~`user3000`은 좌석 선점 동시성 테스트처럼 서로 다른 실제 유저가 필요한 경우를
대비해 추가한 계정입니다. 풀 크기가 breakpoint 테스트 목표 VU(3,000)와 같아야 서로 다른 VU가 같은
계정을 공유하지 않는다 (공유 시 좌석 해제가 서로 충돌해 `confirmPayment`가 오탐 400을 낸다).

## 디렉토리 구조

```
k6/
├── lib/
│   ├── config.js   # 환경변수 기반 공용 설정
│   ├── auth.js     # 로그인 헬퍼, 인증 헤더 구성, 테스트 계정 라운드로빈 배정
│   └── api.js      # 5개 API(대기열/좌석/결제) 공용 호출 함수
├── stages/
│   ├── 1-baseline/         # 1단계: API별 개별 부하 (VU 10~50, 기준선 측정)
│   ├── 2-focused-load/     # 2단계: 핵심 구간 집중 부하 (대기열 몰림, 좌석 경쟁)
│   └── 3-e2e-scenario/     # 3단계: 로그인→대기열→좌석→결제 전체 흐름 + 시스템 전체 breakpoint
├── scripts/
│   ├── verify-seat-contention.sh    # 좌석 선점 동시성 테스트 사후 검증 (Redis 조회)
│   └── reset-payment-test-data.sh   # 결제 확정 부하테스트 후 DB 초기 시드 상태로 리셋
└── results/    # k6 --out json 결과 저장 (git-ignore)
```

## 실행 방법

### 1단계: 단위 테스트 (베이스라인)

```bash
k6 run k6/stages/1-baseline/queue-register.js
k6 run k6/stages/1-baseline/queue-status.js
k6 run k6/stages/1-baseline/queue-active.js
k6 run k6/stages/1-baseline/seat-claim.js
k6 run k6/stages/1-baseline/payment-confirm.js
```

각 스크립트는 10초간 VU 0 → 50으로 증가(ramp-up)한 뒤, 30초간 VU 50을 유지(steady state)하고,
10초간 0으로 감소(ramp-down)하며 종료합니다. steady state 구간의 `http_req_duration` p95, 에러율을
확인해 정상 상태의 기준선으로 삼습니다.

### 2단계: 핵심 구간 집중 부하

이 단계는 Load Test 하나가 아니라, 성능 테스트의 여러 유형을 목적에 맞게 나눠서 구성했습니다.
아래는 유형별 정의와 이 저장소에서 무엇이 그에 해당하는지 정리한 표입니다.

| 유형 | 정의 | 해당 스크립트 |
|---|---|---|
| Load Test | 사전에 정한(예상되는) 피크 부하에서 정상 동작 여부 검증 | `1-baseline/*` (steady state 구간), `3-e2e-scenario/ticket-open.js` |
| Spike Test | 갑작스러운 사용량 급증 재현 | `queue-spike.js` |
| Breakpoint Test | 목표치를 정하지 않고 부하를 계속 늘려 시스템이 실제로 무너지는 지점을 탐색 | `3-e2e-scenario/ticket-open-breakpoint.js` (아래 3단계 참고) |
| (동시성 검증) | 동일 리소스에 대한 경쟁 상황에서 데이터 정합성 확인 | `seat-contention.js` |

> **Stress/Breakpoint Test는 왜 API 하나만 단독으로 테스트하지 않는가**: 처음에는 `queue-register`
> API 하나만 고립시켜 반복 호출하는 Stress/Breakpoint 스크립트를 별도로 두었으나, 이 방식은 그
> API 자체의 처리 한계만 보여줄 뿐, 실제 티켓 오픈처럼 여러 API(등록/폴링/좌석선점/결제)가 동시에
> 섞여 DB 커넥션 풀·스레드 풀 같은 공유 자원을 두고 경쟁할 때 발생하는 병목은 재현하지 못한다는
> 한계가 있었다. 그래서 단일 API 전용 Stress/Breakpoint 스크립트는 제거하고, 3단계의 전체 흐름
> 시나리오를 breakpoint 패턴으로 확장한 `ticket-open-breakpoint.js` 하나로 "시스템 전체가 실제
> 트래픽 믹스 아래에서 어디까지 버티는가"를 검증하는 쪽으로 통합했다.

```bash
# 대기열 몰림 재현 (VU 0 → 1,000까지 ramp-up, 등록 시각~active 확인까지 지연시간 측정)
k6 run k6/stages/2-focused-load/queue-spike.js

# 좌석 선점 동시성 (서로 다른 유저 25명이 동일 좌석에 동시 claim)
k6 run k6/stages/2-focused-load/seat-contention.js
```

`queue-spike.js` 실행 후 요약의 `activation_delay`(대기열 등록~입장 확정 지연시간)와
`activation_timeouts`(60초 내 미승격 건수)를 확인합니다.

`seat-contention.js` 실행 후 콘솔에 출력되는 `SCHEDULE_ID`/`SEAT_ID` 값으로 Redis 실제 상태를
교차 검증합니다.

```bash
bash k6/scripts/verify-seat-contention.sh 1 RCONTEST1234567
```

`claim_success` 카운터가 정확히 1이고, 스크립트가 출력하는 Redis 최종 소유자가 그 1명과 일치하면
중복 선점 없이 정상 동작한 것입니다.

> **로컬 장비 한계에 대한 참고**: VU를 순간적으로(예: `--vus 500` 즉시 투입) 몰아넣으면 로그인 응답이
> 비어오며 스크립트가 죽는 현상을 확인했습니다. 반드시 ramp-up(단계적 증가) 방식으로 VU를 올려야 하며,
> 로컬 환경에서는 1,000 VU까지 ramp-up 시 에러율 0%(p95 약 1.3초)로 검증되었습니다. 5,000 VU까지
> 시도하려면 별도 부하 발생 서버(k6 cloud 또는 별도 머신)가 필요할 수 있습니다.

### 3단계: 전체 시나리오 (E2E)

```bash
k6 run k6/stages/3-e2e-scenario/ticket-open.js
```

로그인 → 대기열 등록 → (3초 폴링) → active 확인 → 좌석 선점 → 결제 확정까지 하나의 가상유저 흐름으로
실행되며, VU 0 → 300까지 1분 내 ramp-up해 "티켓 오픈 1분" 상황을 재현합니다. `e2e_flow_duration`으로
전체 흐름 소요시간을, `flow_completed`/`flow_timed_out`으로 완주/타임아웃 건수를 확인합니다.

> **폴링 방식**: 실제 `waiting.html`은 3초마다 `status`(순번 조회, UI 갱신용)와 `active`(입장 가능
> 여부)를 항상 함께 호출하지만, 이 스크립트는 `active`만 폴링합니다. 실제 폴링 트래픽의 절반만
> 재현하고 있다는 뜻이라, 정확한 부하량이 중요한 테스트라면 `pollStatus` 호출 추가가 필요합니다
> (아래 `ticket-open-breakpoint.js`에는 이미 반영되어 있습니다).

#### 시스템 전체 Breakpoint Test

```bash
k6 run k6/stages/3-e2e-scenario/ticket-open-breakpoint.js
```

`ticket-open.js`와 같은 흐름(로그인→등록→폴링→좌석선점→결제확정)을 쓰되, 고정된 VU 300 대신
목표치를 정하지 않고 VU를 계속 늘려(최대 3,000까지, 총 약 10분) **시스템 전체가 실제로 무너지는
지점**을 찾습니다. `2-focused-load`의 단일 API breakpoint와 달리, 등록/폴링/좌석선점/결제 API가
동시에 섞여 공유 자원을 두고 경쟁하는 상황을 그대로 재현합니다. 폴링도 `pollStatus`+`checkActive`를
실제 `waiting.html`처럼 함께 호출합니다.

폴링 예산은 60초가 아니라 **테스트 전체 길이(630초 = stages 합 600초 + gracefulRampDown 30초)**로
잡혀 있습니다. 승격이 안 되면 포기하고 새로 등록하는 게 아니라(그렇게 하면 대기열 맨 뒤에 재등록되어
큐를 인위적으로 부풀립니다), 승격되거나 테스트가 끝날 때까지 한 유저가 계속 기다립니다.

등록/폴링/입장확인/좌석선점/결제확정 5개 API 각각에 대해 에러율(`rate<0.05`)과 p95 응답시간
(`p(95)<5000`)을 **요청 종류별로 따로** 검사하며, 어느 하나라도 깨지면 자동 중단(`abortOnFail`)됩니다.
집계(aggregate) 지표 하나로 뭉치지 않은 이유는, `pollStatus`/`checkActive`는 VU당 최대 210회 반복
호출되는 반면 `registerQueue`/`claimSeat`/`confirmPayment`는 VU당 1회뿐이라, 집계로 판단하면
표본 수가 압도적인 폴링 요청에 희석돼 `claimSeat`처럼 저빈도 요청 하나만 콕 집어 느려지는 상황을
놓칠 수 있기 때문입니다. 요청별로 나누면 abort 메시지에 `http_req_duration{name:claimSeat}`처럼
**어느 요청이 원인인지 그대로 남아**, 사후 분석 없이 바로 원인을 알 수 있습니다 (`confirmPayment`의
threshold는 서버가 `toss.payments.mock-enabled=true`로 기동되어 있어야 유효합니다 — 위 "결제
확정(confirm) 테스트 제약과 mock 모드" 참고).

> **"미승격 비율"을 breakpoint 조건에서 뺀 이유**: `QueueScheduler`는 3초마다 스케줄별로 정확히
> 10명씩 FIFO 승격한다 (`BATCH_SIZE=10`, `fixedDelay=3000ms`) — 테스트 전체 길이(630초) 동안
> 승격 가능한 최대 인원은 시스템 상태와 무관하게 (630/3)×10 = **2,100명이 상한**이다. 이 스크립트는
> VU를 최대 3,000까지, 전부 같은 스케줄에 몰아넣으므로 목표 VU가 이 상한을 넘는 이상 서버가
> 완전히 정상이어도 일부는 테스트가 끝날 때까지 승격될 수 없다. 즉 "미승격"은 장애가 아니라
> 정상적인 FIFO 대기열의 결과이므로, 이를 실패 조건에 넣으면 시스템이 멀쩡한데도 오탐 abort된다.
> `flow_timed_out_rate`는 여전히 참고 지표로 수집하되 threshold에서는 제외했다. 대신 "요청 자체에
> 서버가 얼마나 빨리 응답하는가"만 재는 `http_req_duration`으로 큐 대기시간과 무관한 진짜 성능
> 저하만 감지한다.

대신 "승격 스케줄러가 설계 처리량을 실제로 냈는가"는 `abortOnFail` 없는 **사후 판정 threshold**로
별도로 확인합니다. 이론상 최대 승격 인원(2,100명 = 630초 ÷ 3초 × 10명)의 95%인 **1,995명 이상이
실제로 큐→승격→좌석선점→결제까지 완주(`flow_completed`)했는지**를 테스트 종료 후 pass/fail로
표시합니다 (테스트 시작 직후엔 당연히 0이라 실시간 중단 조건으로는 쓸 수 없어 `abortOnFail`을
빼고 일반 threshold로만 등록했습니다).

중단 시점의 VU 수는 콘솔 로그에서 확인하거나, `K6_WEB_DASHBOARD=true`로 실행해 웹 대시보드에서
실시간으로 관찰할 수 있습니다 (위 "결과 저장 및 시각화" 참고).

### 결제 확정(confirm) 테스트 제약과 mock 모드

`PaymentApiController.confirm()`은 기본적으로 서버가 보유한 토스 시크릿키로 실제 토스 결제승인 API를
호출합니다. 진짜 200 성공 응답을 받으려면 토스 테스트 결제창을 실제로 거쳐 발급된 1회성 `paymentKey`가
필요하며, k6에서 다량의 실제 paymentKey를 미리 확보하는 것은 비현실적입니다.

그래서 서버를 `toss.payments.mock-enabled=true`로 기동하면, `TossPaymentClient`가 `MockTossPaymentClient`
구현체로 교체되어 실제 Toss 호출 없이 항상 승인 성공을 반환합니다. 이 모드에서는 더미 `paymentKey`로도
`confirmPayment`가 200을 받고 DB 쓰기 경로(Reservation/Ticket/Payment 저장)까지 실제로 실행되므로,
이 저장소의 결제 관련 부하테스트(`payment-confirm.js`, `ticket-open.js`/`ticket-open-breakpoint.js`의
결제 단계)는 **mock-enabled=true로 기동된 서버를 대상으로 실행하는 것을 전제**로 합니다. mock이 꺼진
서버에 그대로 돌리면 여전히 전부 실패(500)하는 게 정상입니다. **`mock-enabled`는 prod 프로파일에서
켜면 기동 자체가 실패하도록 가드되어 있어, 운영 환경에 실수로 반영될 위험은 없습니다.**

mock 모드로 기동하는 방법 (택1):

```bash
# gradlew로 직접 실행할 때
./gradlew bootRun --args='--toss.payments.mock-enabled=true'
```

```yaml
# docker-compose.yml의 ticketplay-app 서비스 environment에 추가
TOSS_PAYMENTS_MOCK_ENABLED: "true"
```

mock 모드에서는 confirmPayment 성공 건마다 실제로 Seat/Ticket/Reservation/Payment row가 새로
쌓입니다(중복 방지 로직이 없어 seatId가 같아도 매번 새 row 생성). k6를 반복 실행하기 전에는
아래 스크립트로 초기 시드 상태로 리셋하세요 (Flyway의 `R__` repeatable migration은 앱 재시작만으로는
재실행되지 않으므로, SQL을 컨테이너에 직접 재실행합니다).

```bash
bash k6/scripts/reset-payment-test-data.sh
```

실제 결제 성공 흐름까지 포함한 전체 성공 케이스(진짜 Toss 연동)를 검증하려면, mock을 끈 상태에서
Playwright 등으로 토스 테스트 결제창을 실제로 거쳐 진짜 `paymentKey`를 발급받은 뒤 VU 1 수준의
스모크 테스트로 별도 확인해야 합니다.

## 결과 저장 및 시각화

### 실시간 그래프 (웹 대시보드)

별도 인프라 설치 없이, k6 내장 웹 대시보드로 테스트 진행 중 VU 수/응답시간/에러율을 실시간 차트로
볼 수 있습니다 (k6 v0.48+, `k6 version`으로 확인).

```bash
# macOS/Linux/Git Bash
K6_WEB_DASHBOARD=true k6 run k6/stages/1-baseline/queue-register.js
```

```powershell
# Windows PowerShell (VAR=value 문법은 지원하지 않으므로 $env: 로 설정)
$env:K6_WEB_DASHBOARD = "true"
k6 run k6/stages/1-baseline/queue-register.js
```

실행 중 브라우저로 `http://localhost:5665`에 접속하면 VU 수, `http_req_duration`(min/avg/p90/p95/max),
요청 수, 에러율이 시간축 그래프로 표시됩니다.

결과를 파일로 남기고 싶다면(포트폴리오 자료용) `K6_WEB_DASHBOARD_EXPORT`를 함께 지정합니다.

```bash
# macOS/Linux/Git Bash
K6_WEB_DASHBOARD=true \
K6_WEB_DASHBOARD_EXPORT=k6/results/queue-register-report.html \
k6 run k6/stages/1-baseline/queue-register.js
```

```powershell
# Windows PowerShell
$env:K6_WEB_DASHBOARD = "true"
$env:K6_WEB_DASHBOARD_EXPORT = "k6/results/queue-register-report.html"
k6 run k6/stages/1-baseline/queue-register.js
```

테스트 종료 시 `k6/results/`에 정적 HTML 리포트가 저장됩니다 (`.gitignore` 처리되어 git에는
커밋되지 않습니다).

> **주의**: 리포트는 기본 집계 주기(10초) 기준 데이터가 충분히 쌓여야 생성됩니다. 테스트가 너무
> 짧으면(대략 20초 미만) `report generation was skipped (not enough data)` 경고와 함께 파일이
> 생성되지 않습니다. 이 저장소의 스크립트는 대부분 30초 이상이라 문제없지만, 짧은 스모크성
> 테스트를 직접 만들 경우 `K6_WEB_DASHBOARD_PERIOD=1s`처럼 집계 주기를 줄여서 실행하세요.

### Raw 데이터 저장 (외부 툴 연동용)

```bash
k6 run --out json=k6/results/queue-spike.json k6/stages/2-focused-load/queue-spike.js
```

`k6/results/`는 git에 커밋되지 않습니다(`.gitignore` 처리).

### 서버/DB/Redis 지표까지 겹쳐 보기 (Prometheus + Grafana)

k6 웹 대시보드는 k6가 관측한 클라이언트 쪽 지표(응답시간, 에러율)만 보여줍니다. "그 시각에 서버는
왜 느려졌는가"(JVM 힙, DB 커넥션 풀, MariaDB/Redis 상태)까지 같은 타임라인에서 보려면 Prometheus가
수집하고 Grafana가 시각화하는 구조가 필요합니다. `docker-compose.yml`에 이미 구성되어 있습니다.

```
Spring Boot Actuator ──┐
MariaDB (mysqld-exporter) ──┼─→ Prometheus (수집/저장, :9090) ─→ Grafana (시각화, :3000)
Redis (redis-exporter) ──┤
k6 (--out experimental-prometheus-rw) ──┘
```

#### 1. 인프라 기동

```bash
./gradlew bootJar -x test
docker compose up -d --build
```

`ticketplay-app`(Actuator `/actuator/prometheus` 노출), `mysqld-exporter`, `redis-exporter`,
`prometheus`, `grafana` 5개 컨테이너가 함께 뜹니다. `docker compose ps`로 모두 `healthy`/`running`인지
확인합니다.

- Prometheus: `http://localhost:9090` → Status → Targets에서 4개 job(`ticketplay-app`,
  `mysqld-exporter`, `redis-exporter`, `prometheus`)이 모두 `UP`인지 확인합니다.
- Grafana: `http://localhost:3000` (계정은 `.env`의 `GRAFANA_ADMIN_USER`/`GRAFANA_ADMIN_PASSWORD` 값).
  Prometheus 데이터소스와 **"TicketPlay Overview"** 대시보드가 자동 프로비저닝되어 있어 별도 설정 없이
  바로 보입니다.

#### 2. k6 지표를 Prometheus로 직접 push하며 실행

```bash
# macOS/Linux/Git Bash
K6_PROMETHEUS_RW_SERVER_URL=http://localhost:9090/api/v1/write \
k6 run --out experimental-prometheus-rw k6/stages/3-e2e-scenario/ticket-open-breakpoint.js
```

```powershell
# Windows PowerShell
$env:K6_PROMETHEUS_RW_SERVER_URL = "http://localhost:9090/api/v1/write"
k6 run --out experimental-prometheus-rw k6/stages/3-e2e-scenario/ticket-open-breakpoint.js
```

테스트를 실행하면서 Grafana 대시보드를 열어두면, k6의 `VUs`/요청 처리량과 서버의 JVM 힙/HikariCP
커넥션/MariaDB 연결 수/Redis 클라이언트 수가 같은 시간축에서 함께 움직이는 것을 볼 수 있습니다.
예를 들어 `claimSeat` 응답시간이 튀는 시점에 HikariCP `pending` 커넥션도 같이 튀면, DB 커넥션 풀이
병목이라는 근거가 됩니다.

> **k6 지표 이름은 k6 버전에 따라 달라질 수 있습니다**: `k6_vus`, `k6_http_reqs_total`은 안정적인
> 이름이라 대시보드에 바로 반영했습니다. 응답시간류는 이 저장소 검증 시점(k6 v2.1.0) 기준으로
> `k6_http_req_duration_p99`처럼 퍼센타일 서픽스가 붙은 게이지로 나갔습니다(환경변수
> `K6_PROMETHEUS_RW_TREND_STATS`로 원하는 통계를 바꿀 수 있습니다). 버전이 다르면 이름이 달라질 수
> 있으니, 대시보드에 응답시간 패널이 비어 있다면 Prometheus `http://localhost:9090/graph`에서
> `{__name__=~"k6_.+"}`로 실제 지표 이름을 확인한 뒤 패널 쿼리를 맞춰주세요.

#### 3. 정리

```bash
docker compose down          # 컨테이너만 정리 (수집된 지표는 보존)
docker compose down -v       # Prometheus/Grafana 데이터까지 완전히 삭제
```

## 다른 환경에서 실행하기

`--env` 옵션으로 대상 서버를 바꿔 동일한 스크립트를 재사용할 수 있습니다.

```bash
k6 run --env BASE_URL=http://dev.example.com:8080 k6/stages/1-baseline/queue-register.js
```

## 범위에서 제외한 것

- **비교 실험(대기열 유무 A/B 테스트)**: 실사용 트래픽이 없는 개인 프로젝트에서 "대기열 도입 필요성"을
  정량 증명하는 것은 목적과 맞지 않아 제외했습니다.
- **장애/한계 테스트(Redis Sentinel 페일오버)**: 이번 범위에서는 다루지 않았습니다.
- **Scalability Test**: 서버 인스턴스 수/스펙을 단계적으로 늘려가며 처리량이 비례하는지 확인해야 하는
  테스트라, 로드밸런서 등 추가 인프라 구성이 선행되어야 합니다. 개인이 로컬로 갖출 수 있는 인프라
  범위를 넘어서 제외했습니다.
- **Endurance Test**: 8시간 이상 장시간 부하를 유지하며 메모리 누수 등을 확인하는 테스트로, 로컬 장비를
  그만큼 점유하며 상시 구동하기 어려워 제외했습니다.
- **컨테이너 CPU/OS 지표(cAdvisor/node-exporter)**: JVM 힙·DB 커넥션 풀·MariaDB/Redis 지표는
  Prometheus+Grafana로 확보했지만(위 "서버/DB/Redis 지표까지 겹쳐 보기" 참고), 컨테이너 단위
  CPU/메모리/디스크 I/O까지는 별도 exporter(cAdvisor 등) 추가가 필요해 이번 범위에서는 제외했습니다.
