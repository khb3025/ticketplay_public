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
