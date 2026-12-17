package com.t08.monitor;

import com.t08.monitor.check.CheckScheduler;
import com.t08.monitor.contract.*;
import com.t08.monitor.judge.MetricStatusRepository;
import com.t08.monitor.judge.StatusJudge;
import com.t08.monitor.support.IntegrationTest;
import com.t08.monitor.target.ServerAdminController;
import com.t08.monitor.target.ServerLookup;
import com.t08.monitor.target.ServerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TEST-07 (설정 변경 적용 시점, FR-04 ④ / UC1 2b). 검사 진행 중 임계값을 바꿔도 그 회차는 시작 시 고정한 snap(D7)으로
 * 끝나고, 다음 회차부터 새 값을 적용하며, 다른 서버 B에는 영향이 없다.
 */
class Test07ConfigChangeTest extends IntegrationTest {

    @Autowired ServerRegistry registry;
    @Autowired ServerAdminController admin;
    @Autowired ServerLookup serverLookup;
    @Autowired StatusJudge statusJudge;
    @Autowired MetricStatusRepository metricStatuses;
    @MockitoBean CheckScheduler checkScheduler;

    private CheckResult cpuCr(long id, double cpu) {
        Readings r = Readings.of(Reading.measured(MetricType.CPU, cpu),
                Reading.measured(MetricType.MEMORY, 10), Reading.measured(MetricType.DISK, 10));
        return new CheckResult(id, HttpOutcome.success(50), r, Instant.now());
    }

    private MetricState cpuState(long id) {
        return metricStatuses.findByServerIdAndMetric(id, MetricType.CPU).orElseThrow().state();
    }

    @Test
    void 진행중_회차는_이전_임계값_다음_회차부터_새_값_B는_영향없음() {
        long a = registry.register("A", "http://a-" + System.nanoTime(),
                new ServerOptions(null, null, null, null, CollectMode.LOCAL, "/", Map.of(MetricType.CPU, 90.0))).id();
        long b = registry.register("B", "http://b-" + System.nanoTime(),
                new ServerOptions(null, null, null, null, CollectMode.LOCAL, "/", Map.of(MetricType.CPU, 90.0))).id();

        // A의 검사 회차 시작: 설정을 고정(임계값 90). CPU 92% 입력.
        CheckSnapshot inFlight = serverLookup.snapshot(a).orElseThrow();
        assertThat(inFlight.threshold(MetricType.CPU)).isEqualTo(90.0);

        // 진행 중에 운영자가 A의 CPU 임계값을 95로 변경
        admin.updateServer(a, new ServerOptions(null, null, null, null, null, null, Map.of(MetricType.CPU, 95.0)));

        // 진행 중 회차는 고정한 snap(90)으로 끝난다 → CPU 92 ≥ 90 → 주의
        statusJudge.judge(a, cpuCr(a, 92), inFlight);
        assertThat(cpuState(a)).isEqualTo(MetricState.WARNING);

        // 다음 회차는 새 값(95)을 적용 → CPU 92 < 95 → 정상
        CheckSnapshot next = serverLookup.snapshot(a).orElseThrow();
        assertThat(next.threshold(MetricType.CPU)).isEqualTo(95.0);
        statusJudge.judge(a, cpuCr(a, 92), next);
        assertThat(cpuState(a)).isEqualTo(MetricState.NORMAL);

        // B는 영향 없음: 자기 임계값 90으로 CPU 92 → 주의
        CheckSnapshot bSnap = serverLookup.snapshot(b).orElseThrow();
        assertThat(bSnap.threshold(MetricType.CPU)).isEqualTo(90.0);
        statusJudge.judge(b, cpuCr(b, 92), bSnap);
        assertThat(cpuState(b)).isEqualTo(MetricState.WARNING);
    }
}
