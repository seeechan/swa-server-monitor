-- V2 (확장 2, 계획서 6.3): 원격 에이전트 접속 설정 3개를 server에 추가한다.
-- 대상·설정 파티션의 "등록 항목 변경"이므로 server 테이블에만 더한다. 판정·이력 테이블은 바뀌지 않는다.
ALTER TABLE server ADD COLUMN agent_url VARCHAR(500);
ALTER TABLE server ADD COLUMN agent_token VARCHAR(300);
ALTER TABLE server ADD COLUMN agent_timeout_ms INT;
