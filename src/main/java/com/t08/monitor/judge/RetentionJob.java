package com.t08.monitor.judge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * 확장 3 — 보존 정책 정리 작업(계획서 7.1, F3). 상태 판정 파티션이 소유한다(검사 결과의 소유자이기 때문).
 * 매일 03:00: 7일 지난 원본(check_result)을 시간 단위로 집계(check_result_hourly)해 넣고 원본을 삭제한다.
 * 1년 지난 집계를 삭제한다. 장애 이력은 지우지 않는다. 판정 트랜잭션과 겹치지 않게 서버 단위로 짧은 트랜잭션을 나눠 돈다.
 */
@Component
public class RetentionJob {

    private static final Logger log = LoggerFactory.getLogger(RetentionJob.class);
    private static final Duration RAW_RETENTION = Duration.ofDays(7);
    private static final Duration HOURLY_RETENTION = Duration.ofDays(365);

    private static final String AGGREGATE_SQL = """
            INSERT INTO check_result_hourly (server_id, hour, total, success, failure, undetermined,
              avg_response_ms, max_response_ms, avg_cpu, max_cpu, avg_memory, max_memory, avg_disk, max_disk)
            SELECT cr.server_id, date_trunc('hour', cr.collected_at) AS hour,
              count(*)::int,
              count(*) FILTER (WHERE cr.http_result = 'SUCCESS')::int,
              count(*) FILTER (WHERE cr.http_result = 'FAILURE')::int,
              count(*) FILTER (WHERE cr.http_result = 'UNDETERMINED')::int,
              avg(cr.response_time_ms), max(cr.response_time_ms),
              avg(cpu.value), max(cpu.value), avg(mem.value), max(mem.value), avg(dsk.value), max(dsk.value)
            FROM check_result cr
            LEFT JOIN measurement cpu ON cpu.check_result_id = cr.id AND cpu.metric = 'CPU' AND cpu.collect_result = 'MEASURED'
            LEFT JOIN measurement mem ON mem.check_result_id = cr.id AND mem.metric = 'MEMORY' AND mem.collect_result = 'MEASURED'
            LEFT JOIN measurement dsk ON dsk.check_result_id = cr.id AND dsk.metric = 'DISK' AND dsk.collect_result = 'MEASURED'
            WHERE cr.server_id = ? AND cr.collected_at < ?
            GROUP BY cr.server_id, date_trunc('hour', cr.collected_at)
            ON CONFLICT (server_id, hour) DO NOTHING
            """;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public RetentionJob(JdbcTemplate jdbc, PlatformTransactionManager txManager) {
        this.jdbc = jdbc;
        this.tx = new TransactionTemplate(txManager);
    }

    @Scheduled(cron = "${monitor.retention.cron:0 0 3 * * *}")
    public void dailyCleanup() {
        run(Instant.now());
    }

    /** 정리 실행(테스트에서 now를 지정해 직접 호출). */
    public void run(Instant now) {
        Timestamp rawCutoff = Timestamp.from(now.minus(RAW_RETENTION));
        Timestamp hourlyCutoff = Timestamp.from(now.minus(HOURLY_RETENTION));

        List<Long> serverIds = jdbc.queryForList(
                "SELECT DISTINCT server_id FROM check_result WHERE collected_at < ?", Long.class, rawCutoff);

        for (Long serverId : serverIds) {
            tx.executeWithoutResult(status -> aggregateAndDelete(serverId, rawCutoff));
        }
        int removedHourly = jdbc.update("DELETE FROM check_result_hourly WHERE hour < ?", hourlyCutoff);
        log.info("RETENTION done servers={} hourlyRemoved={}", serverIds.size(), removedHourly);
    }

    private void aggregateAndDelete(long serverId, Timestamp rawCutoff) {
        jdbc.update(AGGREGATE_SQL, serverId, rawCutoff);
        int removed = jdbc.update(
                "DELETE FROM check_result WHERE server_id = ? AND collected_at < ?", serverId, rawCutoff);
        log.info("RETENTION serverId={} rawRemoved={}", serverId, removed);
    }
}
