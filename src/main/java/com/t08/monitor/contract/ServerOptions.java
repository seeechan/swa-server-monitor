package com.t08.monitor.contract;

import java.util.Map;

/**
 * 운영자가 제출한 설정 묶음(External Event 2·3의 options/changes). 미지정 값은 null로 두고 Server가 기본값을 적용한다.
 * 확장 2에서 에이전트 접속 설정 3개가 추가됐다(계획서 6.3, 등록 항목 변경).
 */
public record ServerOptions(
        Integer periodMs,
        Integer httpTimeoutMs,
        Integer failThreshold,
        Integer recoverThreshold,
        CollectMode collectMode,
        String diskPath,
        Map<MetricType, Double> thresholds,
        String agentUrl,
        String agentToken,
        Integer agentTimeoutMs) {

    public ServerOptions {
        thresholds = thresholds == null ? Map.of() : Map.copyOf(thresholds);
    }

    /** 기존 7-인자 호환(에이전트 설정 없음). */
    public ServerOptions(Integer periodMs, Integer httpTimeoutMs, Integer failThreshold, Integer recoverThreshold,
                         CollectMode collectMode, String diskPath, Map<MetricType, Double> thresholds) {
        this(periodMs, httpTimeoutMs, failThreshold, recoverThreshold, collectMode, diskPath, thresholds,
                null, null, null);
    }

    /** 아무 설정도 지정하지 않음(모두 기본값). */
    public static ServerOptions empty() {
        return new ServerOptions(null, null, null, null, null, null, Map.of());
    }
}
