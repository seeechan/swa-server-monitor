-- V3 (확장 3, 계획서 7.1): 데이터 저장 아키텍처. 1시간 단위 집계 테이블.
-- 매일 03:00 RetentionJob이 7일 지난 원본(check_result)을 시간 단위로 집계해 넣고 원본을 삭제한다.
-- 원본 7일 / 집계 1년 / 장애 이력 영구(확정 결정). 소유 파티션: 상태 판정(검사 결과의 소유자).
CREATE TABLE check_result_hourly (
  server_id BIGINT NOT NULL REFERENCES server(id),
  hour TIMESTAMPTZ NOT NULL,
  total INT NOT NULL,
  success INT NOT NULL,
  failure INT NOT NULL,
  undetermined INT NOT NULL,
  avg_response_ms DOUBLE PRECISION,
  max_response_ms BIGINT,
  avg_cpu DOUBLE PRECISION, max_cpu DOUBLE PRECISION,
  avg_memory DOUBLE PRECISION, max_memory DOUBLE PRECISION,
  avg_disk DOUBLE PRECISION, max_disk DOUBLE PRECISION,
  PRIMARY KEY (server_id, hour)
);
