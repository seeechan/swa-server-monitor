# 테스트 결과 (TEST-01~07, ARCH, UNIT)

> 실행: Claude Code(로컬, 맥북). 환경: JDK 22(소스 17), Spring Boot 3.5.0, PostgreSQL 16(Testcontainers), Docker Desktop.
> 모의값(WireMock 응답, 지정 지표)과 실측값은 구분해 표기한다. 각 테스트는 ID별 기대값·실측값·통과 여부를 적는다.

## 요약 (base 시점, 2026-12-08)

| ID | 검증 대상 | 기대값 | 실측값 | 통과 |
|---|---|---|---|---|
| TEST-01 | QAS-01 장애 판정 | 일시 실패 이력 0건 / 3회째 1건 / 4회째 같은 ID / 첫 성공 종료 0건 / 두 번째 성공 복구 종료 1건 | 동일 | ✅ |
| TEST-02 | QAS-02 저장 일관성 | 부분 반영 0건(주의·연속실패2·CPU정상·마지막유효시각유지·이력/결과 0건), 오류 로그, 다음 회차 장애 확정 | 동일(JUDGE_SAVE_FAILED 로그 확인) | ✅ |
| TEST-05 | QAS-04 동시 실행 | A 타임아웃 중 B 시작, B 누락 0회, B 시작 지연 ≤ 1초, A 타임아웃은 회차마다 HTTP 실패 1회 | B 누락 0, 지연 ≤ 1초, A 5회 모두 FAILURE·TIMEOUT | ✅ |
| TEST-06 | 삭제·판정 경합 | 삭제 먼저→결과 폐기 / 판정 먼저→결과 보존 후 모니터링 중단 종료 | 동일(서버 행 FOR UPDATE 직렬화) | ✅ |
| TEST-07 | 설정 변경 적용 시점 | 진행 중 회차 이전 값(주의), 다음 회차 새 값(정상), B 영향 0 | 동일(snap 고정 D7) | ✅ |
| ARCH | ArchUnit 파티션 경계 | 허용 경로 밖 의존 0, 다른 파티션 엔티티 참조 0, judge의 CollectSpec·CollectMode 미참조 | 10개 규칙 모두 통과 | ✅ |
| UNIT | applyHttp 전이표·ThresholdRule·합산·DC-11 검증 | 각 규칙대로 | 전이 8·규칙 3·합산 4·검증 5 통과 | ✅ |
| 보존·분석 | RetentionJob, 분석 창·데이터셋 | 7일 원본 집계·삭제·이력 보존 / 장애 직전 N분 창·레이블 | `Test08RetentionAnalysisTest` 2건 통과 | ✅ |

**전체 48개 테스트 통과(`./gradlew test`, BUILD SUCCESSFUL, 약 55초). TEST-05는 실제 10초 주기로 약 1분.**

| TEST-03 | QAS-03 규칙 확장 | 수집·이력 수정 0곳, 신규 규칙 발동·해제, 기존 판정 회귀 | 발동(CPU95+응답1200→주의)·해제(CPU50→정상)·회귀(응답2500→주의), diff: check 0·incident 0·judge 0·rule +1 | ✅ |

| TEST-04 | QAS-03b 수집기 확장 | 판정·이력 수정 0곳, 로컬·원격 같은 입력 판정 동일, ①CPU95→정상·CPU주의·이력0 ②수집실패→검사불가 ③수집안함 회귀 | 동일(RemoteAgentMetricsCollector+WireMock 에이전트), diff: judge 0·incident 0, 변경은 contract·target·check·ui | ✅ |

### TEST-04 (QAS-03b) — `Test04RemoteCollectorTest` + `docs/evidence/ext-rule__ext-agent.md`
- `RemoteAgentMetricsCollector`(JDK HttpClient, X-Agent-Token, 제한시간) 추가. WireMock을 에이전트로 세워 실제 수집 → Readings.
- ① CPU 95%(에이전트 MEASURED) → CPU 주의, 서버 정상, 이력 0. 로컬 동일 입력(수동 Readings)과 판정 **동일**.
- ② CPU 수집 실패(에이전트 FAILED) → CPU 검사 불가, 서버 정상, 이력 0. ③ 수집 안 함 → 해당 없음. 추가: 에이전트 중지 → 3지표 FAILED.
- `scripts/diff-by-partition ext-rule ext-agent`: **judge·incident 각 0**, 변경은 contract(3)·target(1)·check(+1·4수정)·ui(2). → 판정·이력 수정 0곳 증명(계획서 6.3 표와 일치).

### TEST-03 (QAS-03) — `Test03CompositeRuleTest` + `docs/evidence/base__ext-rule.md`
- 복합 규칙 `LatencyUnderCpuPressureRule`(judge/rule에 @Component 1개) 추가. 발동: CPU 95%(≥90) + 응답 1200ms(≥2000×0.5)인데 1200<2000이라 기본 규칙만으론 정상 → 복합 규칙이 응답 지연 **주의**. 해제: CPU 50%<90 → 정상. 회귀: 응답 2500≥2000 → 기본 규칙대로 주의.
- `scripts/diff-by-partition base ext-rule`: **rule +1**, check·judge·incident **각 0**. → 수집·이력 수정 0곳 증명.

## 상세

### TEST-01 (QAS-01) — `Test01IncidentJudgementTest`
- 방식: Testcontainers + WireMock. `CheckController.runCheck` 직접 호출, 회차마다 WireMock 응답 지정(모의값: 200/500).
- 일시 실패(실패→실패→성공): 장애 이력 **0건**.
- 지속 실패(실패×4→성공×2): 3회째 진행 중 이력 **1건** 생성, 4회째 **같은 ID** 유지, 첫 성공 종료 **0건**, 두 번째 성공에서 복구 종료 **1건**(EndReason=RECOVERED).

### TEST-02 (QAS-02) — `Test02StorageConsistencyTest`
- 방식: `@MockitoSpyBean` 검사 결과 저장소. 3번째 실패 회차(모의 CPU 95%)의 `save`에서 예외 주입.
- 결과: 상태 주의, 연속 실패 2, CPU 정상, 마지막 유효 검사 시각 유지, 이번 검사 결과·새 이력 **0건**, `JUDGE_SAVE_FAILED` 오류 로그 존재.
- 다음 회차(저장 정상, HTTP 실패): 새 검사 결과로 판정 → 연속 실패 3회째에 장애 확정.

### TEST-05 (QAS-04) — `Test05SchedulerConcurrencyTest`
- 방식: 실제 `ThreadPoolTaskScheduler`(poolSize 8). A·B 예정 시각 동일(firstExpected 겹침), 주기 10초·제한 3초, 각 5회. A는 WireMock 5초 지연(모의)로 매회 타임아웃. Awaitility로 대기.
- 결과: B 누락 **0회**, B 시작 지연 **≤ 1초**, A는 회차마다 HTTP 실패(FAILURE·TIMEOUT). 실제 약 1분 소요.

### TEST-06 (삭제·판정 경합) — `Test06DeleteJudgeRaceTest`
- 방식: 두 스레드로 반영 순서를 강제(각 순서). 두 트랜잭션 모두 서버 행을 `SELECT … FOR UPDATE`로 잠가 직렬화.
- 삭제 먼저: judge의 `lockAndCheckActive`가 false → 그 회차 결과 폐기, 새 이력 없음.
- 판정 먼저: 장애 확정·이력 생성 후, 삭제가 진행 중 이력을 **MONITORING_STOPPED**로 종료.

### TEST-07 (설정 변경 적용 시점) — `Test07ConfigChangeTest`
- 방식: 회차 시작 시 `snapshot` 고정(D7) 후 운영자가 임계값 변경. 진행 중 회차는 고정 snap(임계값 90)으로 CPU 92%→주의, 다음 회차는 새 값(95)으로 정상. B(임계값 90)는 영향 없음(주의).

### ARCH — `PartitionArchTest`
- contract는 다른 파티션 미의존 / judge는 CollectSpec·CollectMode 미참조 / incident는 contract 외 미의존 /
  judge→check·query·ui 금지 / check→incident·query·ui 금지 / target→check·query·ui 금지 /
  ui는 아무도 의존 안 함 / 다른 파티션의 target·judge·incident 엔티티 미참조. (10개 전부 통과)

### UNIT
- `ServerStatusApplyHttpTest`(8): 전이표 전체(정상/주의/장애/복구/판정 불가/첫 검사 대기/확정 1회).
- `ThresholdRuleTest`(3): 자원 임계값, 수집 실패·대상 아님, 응답 지연(성공 회차만).
- `MetricAggregatorTest`(4): 합산 우선순위 WARNING>NORMAL>UNAVAILABLE>NOT_APPLICABLE.
- `ServerValidationTest`(5): DC-11(제한시간<주기, 횟수≥1, 임계값 0~100, 필수값), 기본값·snapshot.
