package com.t08.monitor.contract;

/**
 * 지표 하나의 수집 결과(개념 모델의 "지표 측정값"). DC-04: 값은 MEASURED일 때만 있다.
 * 수집 방식이 무엇이든 같은 형식으로 반환한다(QAS-03b, Maintain existing interfaces).
 */
public record Reading(MetricType metric, CollectResult result, Double value, String reason) {

    public static Reading measured(MetricType metric, double value) {
        return new Reading(metric, CollectResult.MEASURED, value, null);
    }

    public static Reading failed(MetricType metric, String reason) {
        return new Reading(metric, CollectResult.FAILED, null, reason);
    }

    public static Reading notCollected(MetricType metric) {
        return new Reading(metric, CollectResult.NOT_COLLECTED, null, null);
    }
}
