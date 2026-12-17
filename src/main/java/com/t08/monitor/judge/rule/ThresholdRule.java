package com.t08.monitor.judge.rule;

import com.t08.monitor.contract.*;

/**
 * 기본 임계값 규칙(현재 구현 4개: CPU·MEMORY·DISK·RESPONSE_TIME). D9.
 * - 자원 지표: 측정값 있음이면 임계값 이상 주의/미만 정상, 수집 실패면 검사 불가, 수집 대상 아님이면 해당 없음.
 * - 응답 지연: HTTP 성공 회차에만 응답 시간으로 판정하고, 실패·판정 불가면 해당 없음(DC-05).
 */
public class ThresholdRule implements MetricRule {

    private final MetricType metric;

    public ThresholdRule(MetricType metric) {
        this.metric = metric;
    }

    @Override
    public MetricVerdict evaluate(CheckResult cr, CheckSnapshot snap) {
        if (metric == MetricType.RESPONSE_TIME) {
            return evaluateResponseTime(cr, snap);
        }
        return evaluateResource(cr, snap);
    }

    private MetricVerdict evaluateResponseTime(CheckResult cr, CheckSnapshot snap) {
        if (cr.http().result() != HttpResult.SUCCESS) {
            return MetricVerdict.of(MetricType.RESPONSE_TIME, MetricState.NOT_APPLICABLE);
        }
        double threshold = snap.threshold(MetricType.RESPONSE_TIME);
        MetricState state = cr.http().elapsedMs() >= threshold ? MetricState.WARNING : MetricState.NORMAL;
        return MetricVerdict.of(MetricType.RESPONSE_TIME, state);
    }

    private MetricVerdict evaluateResource(CheckResult cr, CheckSnapshot snap) {
        Reading r = cr.reading(metric);
        MetricState state = switch (r.result()) {
            case MEASURED -> r.value() >= snap.threshold(metric) ? MetricState.WARNING : MetricState.NORMAL;
            case FAILED -> MetricState.UNAVAILABLE;
            case NOT_COLLECTED -> MetricState.NOT_APPLICABLE;
        };
        return MetricVerdict.of(metric, state);
    }
}
