package com.t08.monitor;

import com.t08.monitor.analysis.AnalysisController;
import com.t08.monitor.check.CheckScheduler;
import com.t08.monitor.contract.*;
import com.t08.monitor.incident.Incident;
import com.t08.monitor.incident.IncidentRepository;
import com.t08.monitor.judge.CheckResultEntity;
import com.t08.monitor.judge.CheckResultRepository;
import com.t08.monitor.judge.MeasurementEntity;
import com.t08.monitor.judge.RetentionJob;
import com.t08.monitor.support.IntegrationTest;
import com.t08.monitor.target.ServerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 확장 3·4 검증. 보존 정책(7일 지난 원본을 시간 집계 후 삭제, 이력 보존)과 분석 파티션(장애 직전 창·레이블 데이터셋).
 */
class Test08RetentionAnalysisTest extends IntegrationTest {

    @Autowired ServerRegistry registry;
    @Autowired CheckResultRepository checkResults;
    @Autowired IncidentRepository incidents;
    @Autowired RetentionJob retentionJob;
    @Autowired AnalysisController analysis;
    @MockitoBean CheckScheduler checkScheduler;

    private long server() {
        return registry.register("s", "http://ra-" + System.nanoTime(), ServerOptions.empty()).id();
    }

    private void saveResult(long serverId, Instant at, HttpResult http, Long responseMs, Double cpu) {
        CheckResultEntity e = new CheckResultEntity(serverId, at, http, responseMs, null, null, null);
        e.addMeasurement(new MeasurementEntity(MetricType.CPU,
                cpu == null ? CollectResult.NOT_COLLECTED : CollectResult.MEASURED, cpu, null));
        e.addMeasurement(new MeasurementEntity(MetricType.MEMORY, CollectResult.NOT_COLLECTED, null, null));
        e.addMeasurement(new MeasurementEntity(MetricType.DISK, CollectResult.NOT_COLLECTED, null, null));
        checkResults.save(e);
    }

    @Test
    void 보존정책_7일_지난_원본을_시간집계_후_삭제하고_이력은_보존한다() {
        long id = server();
        Instant now = Instant.now();
        Instant oldHour = now.minus(Duration.ofDays(8));         // 같은 시간대 2건
        saveResult(id, oldHour, HttpResult.SUCCESS, 100L, 50.0);
        saveResult(id, oldHour.plus(Duration.ofMinutes(5)), HttpResult.FAILURE, 3000L, 95.0);
        saveResult(id, now.minus(Duration.ofHours(1)), HttpResult.SUCCESS, 120L, 10.0); // 최근(보존)
        // 삭제되면 안 되는 장애 이력
        incidents.save(new Incident(id, oldHour, FailureCause.TIMEOUT, null));

        retentionJob.run(now);

        Integer remaining = jdbc.queryForObject(
                "select count(*) from check_result where server_id=?", Integer.class, id);
        assertThat(remaining).isEqualTo(1); // 최근 1건만 남음
        Integer total = jdbc.queryForObject(
                "select total from check_result_hourly where server_id=?", Integer.class, id);
        assertThat(total).isEqualTo(2);     // 7일 지난 2건이 1시간 집계로
        Integer success = jdbc.queryForObject(
                "select success from check_result_hourly where server_id=?", Integer.class, id);
        assertThat(success).isEqualTo(1);
        Integer incidentCount = jdbc.queryForObject(
                "select count(*) from incident where server_id=?", Integer.class, id);
        assertThat(incidentCount).isEqualTo(1); // 이력 보존
    }

    @Test
    void 분석_장애_직전_N분_창과_레이블_데이터셋() {
        long id = server();
        Instant confirmed = Instant.now().minus(Duration.ofHours(2));
        // 확정 직전 10분 창 안(3건)과 밖(1건)
        saveResult(id, confirmed.minus(Duration.ofMinutes(9)), HttpResult.FAILURE, 3000L, 90.0);
        saveResult(id, confirmed.minus(Duration.ofMinutes(5)), HttpResult.FAILURE, 3000L, 92.0);
        saveResult(id, confirmed.minus(Duration.ofMinutes(1)), HttpResult.FAILURE, 3000L, 95.0);
        saveResult(id, confirmed.minus(Duration.ofMinutes(20)), HttpResult.SUCCESS, 100L, 10.0); // 창 밖
        Incident inc = incidents.save(new Incident(id, confirmed, FailureCause.TIMEOUT, null));

        AnalysisWindow window = analysis.incidentWindow(inc.id(), 10);
        assertThat(window.precedingResults()).hasSize(3); // 10분 창 안 3건
        assertThat(window.incident().serverId()).isEqualTo(id);

        List<DatasetRow> rows = analysis.dataset(10, Instant.now());
        List<DatasetRow> forServer = rows.stream().filter(r -> r.serverId() == id).toList();
        assertThat(forServer).hasSize(4);
        assertThat(forServer.stream().filter(r -> r.label() == 1)).hasSize(3); // 창 안 3건 레이블 1
        assertThat(forServer.stream().filter(r -> r.label() == 0)).hasSize(1); // 창 밖 1건 레이블 0
    }
}
