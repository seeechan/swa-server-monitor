package com.t08.monitor.contract;

/** HTTP 검사 결과. 정책 1장, UC1 3a·4a. 시간 초과는 FAILURE(판정 불가 아님). */
public enum HttpResult {
    SUCCESS,      // 성공(제한시간 안 2xx)
    FAILURE,      // 실패(연결 실패·시간 초과·2xx 외)
    UNDETERMINED  // 판정 불가(모니터링 시스템 내부 오류)
}
