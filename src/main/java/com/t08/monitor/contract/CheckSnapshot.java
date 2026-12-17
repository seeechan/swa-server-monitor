package com.t08.monitor.contract;

import java.util.Map;

/**
 * 회차 시작 때 고정한 설정·판정 기준(snap, D7). 저장하지 않고 UC1→UC2로 전달만 한다.
 * check는 httpTimeoutMs·collectSpec을, judge는 failThreshold·recoverThreshold·thresholds만 읽는다.
 * (judge가 collectSpec을 읽지 않으므로 judge는 CollectSpec·CollectMode를 참조하지 않는다 — QAS-03b.)
 */
public record CheckSnapshot(
        long serverId,
        String url,
        int periodMs,
        int httpTimeoutMs,
        int failThreshold,
        int recoverThreshold,
        Map<MetricType, Double> thresholds,
        CollectSpec collectSpec) {

    public CheckSnapshot {
        thresholds = Map.copyOf(thresholds);
    }

    /** 지표 임계값(판정 규칙이 읽는다). */
    public double threshold(MetricType metric) {
        return thresholds.get(metric);
    }
}
