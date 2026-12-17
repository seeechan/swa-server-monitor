package com.t08.monitor;

import com.t08.monitor.check.CheckScheduler;
import com.t08.monitor.contract.*;
import com.t08.monitor.incident.IncidentRepository;
import com.t08.monitor.judge.MetricStatusRepository;
import com.t08.monitor.judge.ServerStatusRepository;
import com.t08.monitor.judge.StatusJudge;
import com.t08.monitor.support.IntegrationTest;
import com.t08.monitor.target.ServerLookup;
import com.t08.monitor.target.ServerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TEST-03 (QAS-03 규칙 확장). 복합 규칙 LatencyUnderCpuPressureRule 추가 후 신규 규칙 발동·해제와 기존 판정 회귀를 본다.
 * 수집·이력 소스 변경 0개는 scripts/diff-by-partition base ext-rule 결과(docs/evidence)로 증명한다.
 */
class Test03CompositeRuleTest extends IntegrationTest {

    @Autowired ServerRegistry registry;
    @Autowired ServerLookup serverLookup;
    @Autowired StatusJudge statusJudge;
    @Autowired MetricStatusRepository metricStatuses;
    @Autowired ServerStatusRepository statuses;
    @Autowired IncidentRepository incidents;
    @MockitoBean CheckScheduler checkScheduler;

    private long server() {
        return registry.register("s", "http://rule-" + System.nanoTime(), ServerOptions.empty()).id();
    }

    private CheckResult cr(long id, double cpu, long responseMs) {
        Readings r = Readings.of(Reading.measured(MetricType.CPU, cpu),
                Reading.measured(MetricType.MEMORY, 10), Reading.measured(MetricType.DISK, 10));
        return new CheckResult(id, HttpOutcome.success(responseMs), r, Instant.now());
    }

    private MetricState respState(long id) {
        return metricStatuses.findByServerIdAndMetric(id, MetricType.RESPONSE_TIME).orElseThrow().state();
    }

    @Test
    void 신규_규칙_발동_CPU부하에서_응답지연이_임계값_절반이면_주의() {
        long id = server();
        CheckSnapshot snap = serverLookup.snapshot(id).orElseThrow(); // CPU 90, 응답 2000
        // CPU 95(≥90) + 응답 1200(≥1000=2000×0.5)이지만 1200<2000 → 기본 ThresholdRule만으론 정상
        statusJudge.judge(id, cr(id, 95, 1200), snap);
        assertThat(respState(id)).isEqualTo(MetricState.WARNING); // 복합 규칙이 더 일찍 경고
        // 회귀: 서버 상태는 HTTP 성공이라 정상, 장애 이력 0건(지표는 상태·이력에 영향 없음)
        assertThat(statuses.findByServerId(id).orElseThrow().state()).isEqualTo(ServerState.NORMAL);
        assertThat(incidents.findByServerIdOrderByConfirmedAtDesc(id)).isEmpty();
    }

    @Test
    void 신규_규칙_해제_CPU가_낮으면_응답지연_정상() {
        long id = server();
        CheckSnapshot snap = serverLookup.snapshot(id).orElseThrow();
        // CPU 50(<90) → 복합 규칙 정상, 응답 1200<2000 → 기본 규칙 정상 → 합산 정상
        statusJudge.judge(id, cr(id, 50, 1200), snap);
        assertThat(respState(id)).isEqualTo(MetricState.NORMAL);
    }

    @Test
    void 회귀_응답시간이_전체_임계값_이상이면_CPU_무관하게_주의() {
        long id = server();
        CheckSnapshot snap = serverLookup.snapshot(id).orElseThrow();
        // 기본 ThresholdRule: 응답 2500≥2000 → 주의(복합 규칙 추가 전과 동일한 판정)
        statusJudge.judge(id, cr(id, 10, 2500), snap);
        assertThat(respState(id)).isEqualTo(MetricState.WARNING);
    }
}
