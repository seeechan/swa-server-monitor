# SWA-T08 · 서버 상태 모니터링 및 장애 감지 시스템

소프트웨어 아키텍처 팀 프로젝트(8팀, 정수혁·오세찬). 설계는 끝났고, 이 저장소에서 구현한다.
최종발표: 2026-12-22 전후. 코드와 관련된 일(구현, 테스트 작성·실행, 결과 기록, 데모 스크립트)은 전부 Claude가 맡는다.

## 작업 전에 반드시 읽을 것 (순서대로)

1. `docs/T08-최종발표-구현계획.md` — **작업 기준서.** 확정 결정, 패키지·DB·빈 구조, 테스트, 확장 4종, 구현 순서·스냅샷, 진행 기록.
2. `docs/T08-중간보고서.md` — 설계 정본(요구사항, 정책, UC, 도메인 모델, Tactic, 협력도, DCD 연산 근거표, TEST-01~07 합격 기준).

계획서와 중간보고서가 충돌하면 중간보고서·정책이 이긴다. 예외는 계획서 2장 "확정 결정"이다.

## 절대 규칙

- **git 커밋·태그·푸시를 하지 않는다.** 커밋과 푸시는 사용자가 직접 한다.
- **끝까지 멈추지 않는다.** 계획서 7장의 단계 1~12를 이어서 모두 구현한다. 단계마다 `./gradlew test`를 통과시킨 뒤 다음 단계로 넘어간다.
- **구현 순서를 섞지 않는다**: 기본 구현 → `base` 스냅샷 → 복합 규칙 → `ext-rule` 스냅샷 → 원격 에이전트 → `ext-agent` 스냅샷 → 보존 정책·분석 → `final` 스냅샷. 스냅샷 비교(`scripts/diff-by-partition`, 결과는 `docs/evidence/`)가 QAS-03·03b의 증거다.
- **파티션 경계**: 패키지 = 파티션(`target`, `check`, `judge`, `incident`, `query`, `ui`, `contract`, 확장 후 `analysis`). 다른 파티션의 엔티티를 import하지 않고, 파티션 밖으로는 값(`contract`)만 내보낸다. 허용 경로 밖 의존을 만들지 않는다. ArchUnit 테스트로 강제한다.
- **judge 패키지는 `CollectSpec`·`CollectMode`를 참조하지 않는다**(수집 방식을 몰라야 QAS-03b가 성립).
- 생성자 주입 순환이 생기지 않게 계획서 3.3의 빈 구조(`ServerLookup` 분리, 커밋 후 이벤트로 일정 등록)를 따른다. 여기서 "커밋"은 DB 트랜잭션 커밋이다.
- 단계마다 `docs/구현-설계대응표.md`(클래스·메서드 → 설계 결정 D번호, Tactic, QAS, UC 단계)와 계획서 11장 진행 기록을 갱신한다. 팀이 이것을 보고 발표에서 설명한다.
- 돌려보지 않은 코드를 완료로 보고하지 않는다.
- 보고서의 역할 분담 서술은 바꾸지 않는다.

## 문서에 없는 세부를 만났을 때

- 중간보고서의 그림(DCD, 협력도, 시퀀스, 배치도)은 사본에 없다. 클래스·연산은 "연산 근거표", 흐름은 협력도 메시지 표와 UC 흐름 표를 기준으로 한다.
- 계획서·보고서에 없는 구현 세부(화면 배치, JSON 필드명, compose 설정, 로그 형식 등)는 **멈추고 묻지 말고** 설계 원칙에 맞게 스스로 정한 뒤, 계획서 11장 진행 기록에 "결정: …"으로 남긴다.
- 멈추고 사용자에게 묻는 경우는 두 가지뿐이다: 정책·합격 기준·파티션 경계를 바꿔야 할 것 같을 때, Docker가 돌지 않아 테스트를 못 돌릴 때.

## 환경

- macOS, JDK 17 이상, Docker Desktop(Testcontainers·PostgreSQL), Git. 시작 시 `java -version`, `docker info`로 확인한다.
- 스택: Java 17, Spring Boot 3.x, Gradle Wrapper, JPA, PostgreSQL 16, Flyway, Thymeleaf, JUnit 5, Testcontainers, WireMock, Awaitility, ArchUnit.
- 실행: `docker compose up -d`(PostgreSQL) → `./gradlew bootRun` → http://localhost:8080
- 테스트: `./gradlew test` (Docker 필요). TEST-05는 실제 10초 주기로 약 1분 걸린다.
