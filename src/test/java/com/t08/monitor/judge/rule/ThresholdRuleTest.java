package com.t08.monitor.judge.rule;

import com.t08.monitor.contract.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** UNIT: ThresholdRule(자원·응답 지연). */
class ThresholdRuleTest {

    private final Instant t = Instant.parse("2026-12-08T00:00:00Z");

    private CheckSnapshot snap() {
        Map<MetricType, Double> th = new EnumMap<>(MetricType.class);
        th.put(MetricType.CPU, 90.0);
        th.put(MetricType.MEMORY, 90.0);
        th.put(MetricType.DISK, 90.0);
        th.put(MetricType.RESPONSE_TIME, 2000.0);
        return new CheckSnapshot(1L, "http://x", 10000, 3000, 3, 2, th, CollectSpec.local("/"));
    }

    private CheckResult cr(HttpOutcome http, Reading cpu) {
        Readings readings = Readings.of(cpu, Reading.notCollected(MetricType.MEMORY), Reading.notCollected(MetricType.DISK));
        return new CheckResult(1L, http, readings, t);
    }

    @Test
    void cpu_측정값이_임계값_이상이면_주의_미만이면_정상() {
        ThresholdRule rule = new ThresholdRule(MetricType.CPU);
        assertThat(rule.evaluate(cr(HttpOutcome.success(100), Reading.measured(MetricType.CPU, 95)), snap()).state())
                .isEqualTo(MetricState.WARNING);
        assertThat(rule.evaluate(cr(HttpOutcome.success(100), Reading.measured(MetricType.CPU, 10)), snap()).state())
                .isEqualTo(MetricState.NORMAL);
    }

    @Test
    void cpu_수집실패는_검사불가_수집대상아님은_해당없음() {
        ThresholdRule rule = new ThresholdRule(MetricType.CPU);
        assertThat(rule.evaluate(cr(HttpOutcome.success(100), Reading.failed(MetricType.CPU, "x")), snap()).state())
                .isEqualTo(MetricState.UNAVAILABLE);
        assertThat(rule.evaluate(cr(HttpOutcome.success(100), Reading.notCollected(MetricType.CPU)), snap()).state())
                .isEqualTo(MetricState.NOT_APPLICABLE);
    }

    @Test
    void 응답지연은_HTTP_성공_회차에만_판정() {
        ThresholdRule rule = new ThresholdRule(MetricType.RESPONSE_TIME);
        // 성공 + 응답 2500ms(>=2000) → 주의
        assertThat(rule.evaluate(cr(HttpOutcome.success(2500), Reading.notCollected(MetricType.CPU)), snap()).state())
                .isEqualTo(MetricState.WARNING);
        // 성공 + 응답 100ms → 정상
        assertThat(rule.evaluate(cr(HttpOutcome.success(100), Reading.notCollected(MetricType.CPU)), snap()).state())
                .isEqualTo(MetricState.NORMAL);
        // 실패 회차 → 해당 없음(DC-05)
        assertThat(rule.evaluate(cr(HttpOutcome.failure(FailureCause.TIMEOUT, 3000, null), Reading.notCollected(MetricType.CPU)), snap()).state())
                .isEqualTo(MetricState.NOT_APPLICABLE);
    }
}
