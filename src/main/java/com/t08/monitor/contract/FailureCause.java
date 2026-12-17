package com.t08.monitor.contract;

/** HTTP 실패 원인("추정" 표기). 정책 1장, UC1 4a. */
public enum FailureCause {
    CONNECTION,     // 연결 실패
    TIMEOUT,        // 시간 초과
    ERROR_RESPONSE  // 2xx 외 응답(코드)
}
