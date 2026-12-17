package com.t08.monitor.contract;

/**
 * HTTP 검사 결과 값(협력 A-3 probe의 반환). 경과 시간은 항상 기록한다(정책 1장).
 * - SUCCESS: elapsedMs = 응답 수신까지의 응답 시간
 * - FAILURE: failureCause(+ ERROR_RESPONSE면 httpStatusCode), elapsedMs = 실제 경과 시간
 * - UNDETERMINED: unavailableReason, elapsedMs = 경과 시간
 */
public record HttpOutcome(
        HttpResult result,
        long elapsedMs,
        FailureCause failureCause,
        Integer httpStatusCode,
        String unavailableReason) {

    public static HttpOutcome success(long elapsedMs) {
        return new HttpOutcome(HttpResult.SUCCESS, elapsedMs, null, null, null);
    }

    public static HttpOutcome failure(FailureCause cause, long elapsedMs, Integer statusCode) {
        return new HttpOutcome(HttpResult.FAILURE, elapsedMs, cause, statusCode, null);
    }

    public static HttpOutcome undetermined(String reason, long elapsedMs) {
        return new HttpOutcome(HttpResult.UNDETERMINED, elapsedMs, null, null, reason);
    }
}
