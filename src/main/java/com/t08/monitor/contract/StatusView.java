package com.t08.monitor.contract;

import java.time.Instant;
import java.util.Map;

/** 현재 상태 조회 결과(G-2 currentStatus). 서버 상태 + 지표별 상태 + HTTP 검사 불가 표시 + 마지막 유효 검사 시각. */
public record StatusView(
        ServerState serverState,
        boolean httpUnavailable,
        Instant lastValidCheckAt,
        Map<MetricType, MetricState> metricStates) {

    public StatusView {
        metricStates = Map.copyOf(metricStates);
    }

    public MetricState metricState(MetricType metric) {
        return metricStates.getOrDefault(metric, MetricState.NOT_APPLICABLE);
    }
}
