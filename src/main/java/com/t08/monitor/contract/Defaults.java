package com.t08.monitor.contract;

/** 서버 상태 정책 9장 기본 설정값(계획서 3.6). 서버별로 바꿀 수 있다. */
public final class Defaults {
    private Defaults() {}

    public static final int PERIOD_MS = 10_000;          // 검사 주기 10초
    public static final int HTTP_TIMEOUT_MS = 3_000;     // HTTP 제한시간 3초
    public static final int FAIL_THRESHOLD = 3;          // 장애 확정 연속 실패 3회
    public static final int RECOVER_THRESHOLD = 2;       // 복구 연속 성공 2회
    public static final double RESOURCE_THRESHOLD = 90.0;    // CPU·메모리·디스크 90%
    public static final double RESPONSE_TIME_THRESHOLD = 2_000.0; // 응답 시간 2초(ms)
    public static final String DISK_PATH = "/";
    public static final CollectMode COLLECT_MODE = CollectMode.NONE; // 수집 안 함

    public static double thresholdDefault(MetricType metric) {
        return metric == MetricType.RESPONSE_TIME ? RESPONSE_TIME_THRESHOLD : RESOURCE_THRESHOLD;
    }
}
