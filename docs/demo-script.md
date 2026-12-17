# 시연 스크립트 (T08)

> 발표 시연 순서와 백업용 녹화 순서. 앱: `http://localhost:8080`. 화면은 5초마다 자동 새로고침된다.

## 0. 준비

```bash
docker compose up -d                 # PostgreSQL
./gradlew bootRun                    # 모니터링 시스템 Y (localhost:8080)
# (로컬 수집 데모) 대상 서비스 X:
python3 demo/target-service.py --port 9000     # 감시 URL http://localhost:9000/ , 제어 http://localhost:9000/control
```

원격 에이전트 데모를 함께 할 때:
```bash
docker compose --profile demo up -d --build agent   # 컨테이너 안에 대상 서비스(9000)+에이전트(9100)
```

## 1. 기본 시연 — 주의 → 장애 → 복구 (QAS-01)

1. 브라우저에서 **+ 새 서버 등록**: 이름 `demo`, URL `http://localhost:9000/`, 자원 수집 `LOCAL`(같은 호스트), 나머지 기본값(주기 10초, 제한 3초, 확정 3회, 복구 2회).
2. 목록에서 `demo`가 **첫 검사 대기 → 정상**으로 바뀌는지 확인(지표 4개 표시).
3. `http://localhost:9000/control`에서 **오류 응답(500)** 클릭 → 목록에서 `demo`가 **주의**(연속 실패 1·2회) → 세 번째 실패에서 **장애**로 바뀜. 상세 화면에 진행 중 장애 1건(원인 추정).
4. **정상(200)** 클릭 → 연속 성공 2회에서 **정상**으로 복구. 상세 화면 장애 이력에 종료 시각·사유(복구) 기록.
5. (선택) **지연(5초)** 클릭 → 제한시간 3초 초과로 실패(TIMEOUT)로 집계됨을 응답/소요 시간에서 확인.

## 2. 원격 에이전트 시연 (확장 2, QAS-03b)

1. `docker compose --profile demo up -d --build agent`로 원격 서버 역할 컨테이너를 띄운다(대상 9000 + 에이전트 9100).
2. **새 서버 등록**: URL `http://localhost:9000/`, 자원 수집 `REMOTE_AGENT`, 에이전트 URL `http://localhost:9100`, 토큰 `demo-token`, 에이전트 제한시간 2000. → 지표 4개가 에이전트에서 수집돼 표시됨.
3. **에이전트만 중지**(컨테이너에서 에이전트 프로세스만) → CPU·메모리·디스크 **검사 불가**, 서버 상태는 HTTP로 계속 **정상**(UC1 5a, UC2 5b). HTTP 판정은 영향 없음.
4. **대상 서비스 중지/오류** → 주의 → 장애 → 재시작 후 복구(1번과 동일한 흐름).
5. `scripts/diff-by-partition ext-rule ext-agent` 결과(`docs/evidence/ext-rule__ext-agent.md`)를 파티션별 표로 보여준다: **상태 판정·장애 이력 수정 0곳**.

## 3. 변경 용이성 증거 (QAS-03·03b)

- `docs/evidence/base__ext-rule.md`: 복합 규칙 추가 → `rule +1`, 검사·수집·장애 이력 **0**.
- `docs/evidence/ext-rule__ext-agent.md`: 원격 수집기 추가 → 상태 판정·장애 이력 **0**, 변경은 contract·대상·설정·검사·수집·화면.

## 4. 분석 데이터 내보내기 (확장 4, F5)

```bash
curl 'http://localhost:8080/api/analysis/incidents/1/window?minutes=10'   # 장애 1건 직전 10분 창
curl 'http://localhost:8080/api/analysis/dataset.csv?minutes=10'          # 레이블 포함 학습용 CSV
```

## 자동 재현 스크립트

```bash
scripts/demo-agent        # 원격 에이전트 서버 등록 + 대상 모드(정상/오류/복구) 자동 토글
```

## 백업용 녹화 순서

1번(기본 주의→장애→복구) → 2번(원격 에이전트, 에이전트 중지 시 지표만 검사 불가) → 3번(증거 표) → 4번(CSV) 순으로 녹화한다.
각 상태 전이는 화면 자동 새로고침(5초)으로 보이므로, 모드 변경 후 약 30~40초(검사 10초×3회 + 제한 3초) 기다렸다 캡처한다.
