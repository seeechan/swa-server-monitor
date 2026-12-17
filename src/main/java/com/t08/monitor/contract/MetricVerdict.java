package com.t08.monitor.contract;

/** 규칙 하나의 판정 결과(협력 B-6.3 evaluate의 반환). 지표와 그 지표의 상태. */
public record MetricVerdict(MetricType metric, MetricState state) {
    public static MetricVerdict of(MetricType metric, MetricState state) {
        return new MetricVerdict(metric, state);
    }
}
