-- V1 기준 스키마 (계획서 3.4). 테이블별 소유 파티션은 주석으로 남긴다.

-- [target] 서버와 서버별 설정
CREATE TABLE server (
  id BIGSERIAL PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  url VARCHAR(500) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  period_ms INT NOT NULL,
  http_timeout_ms INT NOT NULL,
  fail_threshold INT NOT NULL,
  recover_threshold INT NOT NULL,
  collect_mode VARCHAR(20) NOT NULL,
  disk_path VARCHAR(300) NOT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL
);
-- DC-10: 같은 URL의 활성 서버는 하나뿐. 동시 등록 경합을 DB가 막는다.
CREATE UNIQUE INDEX ux_server_active_url ON server(url) WHERE active;

-- [target] 주의 기준(서버별 지표 임계값)
CREATE TABLE alert_criterion (
  id BIGSERIAL PRIMARY KEY,
  server_id BIGINT NOT NULL REFERENCES server(id),
  metric VARCHAR(20) NOT NULL,
  threshold DOUBLE PRECISION NOT NULL,
  UNIQUE(server_id, metric)
);

-- [judge] 서버 상태
CREATE TABLE server_status (
  server_id BIGINT PRIMARY KEY REFERENCES server(id),
  state VARCHAR(20) NOT NULL,
  consecutive_success INT NOT NULL,
  consecutive_failure INT NOT NULL,
  http_unavailable BOOLEAN NOT NULL,
  last_valid_check_at TIMESTAMPTZ
);

-- [judge] 지표 상태
CREATE TABLE metric_status (
  server_id BIGINT NOT NULL REFERENCES server(id),
  metric VARCHAR(20) NOT NULL,
  state VARCHAR(20) NOT NULL,
  PRIMARY KEY(server_id, metric)
);

-- [judge] 검사 결과(회차 판정 결과로 저장)
CREATE TABLE check_result (
  id BIGSERIAL PRIMARY KEY,
  server_id BIGINT NOT NULL REFERENCES server(id),
  collected_at TIMESTAMPTZ NOT NULL,
  http_result VARCHAR(20) NOT NULL,
  response_time_ms BIGINT,
  failure_cause VARCHAR(30),
  http_status_code INT,
  unavailable_reason VARCHAR(300)
);
CREATE INDEX ix_check_result_server_time ON check_result(server_id, collected_at DESC);

-- [judge] 지표 측정값
CREATE TABLE measurement (
  id BIGSERIAL PRIMARY KEY,
  check_result_id BIGINT NOT NULL REFERENCES check_result(id) ON DELETE CASCADE,
  metric VARCHAR(20) NOT NULL,
  collect_result VARCHAR(20) NOT NULL,
  value DOUBLE PRECISION,              -- DC-04: 값 없음은 NULL (0으로 대체 안 함)
  reason VARCHAR(300)
);

-- [incident] 장애 이력
CREATE TABLE incident (
  id BIGSERIAL PRIMARY KEY,
  server_id BIGINT NOT NULL REFERENCES server(id),
  confirmed_at TIMESTAMPTZ NOT NULL,
  cause VARCHAR(30) NOT NULL,
  cause_code INT,
  ended_at TIMESTAMPTZ,
  end_reason VARCHAR(20),
  CHECK (ended_at IS NULL OR ended_at >= confirmed_at)   -- DC-08
);
-- DC-06: 진행 중(종료 시각 없음) 이력은 서버당 최대 1건
CREATE UNIQUE INDEX ux_incident_ongoing ON incident(server_id) WHERE ended_at IS NULL;
