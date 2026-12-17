package com.t08.monitor.contract;

/** 장애 이력 종료 사유. 정책 4장, FR-03 ④. */
public enum EndReason {
    RECOVERED,          // 복구
    MONITORING_STOPPED  // 모니터링 중단(서버 삭제)
}
