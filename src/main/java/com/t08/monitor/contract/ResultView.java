package com.t08.monitor.contract;

import java.time.Instant;
import java.util.Map;

/** 검사 결과 한 건(G-3 recentResults, 최신순 50건). 지표별 측정값·수집 결과를 함께 보여준다. */
public record ResultView(
        Instant collectedAt,
        HttpResult httpResult,
        Long responseTimeMs,
        FailureCause failureCause,
        Integer httpStatusCode,
        String unavailableReason,
        Map<MetricType, Reading> readings) {

    public ResultView {
        readings = Map.copyOf(readings);
    }
}
