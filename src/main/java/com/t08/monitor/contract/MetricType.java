package com.t08.monitor.contract;

/**
 * 지표. 개념 모델의 Metric은 협력에서 메시지를 받지 않아 열거형이 됐다(중간보고서 "개념 모델과 달라진 점" 1).
 * CPU·MEMORY·DISK는 자원 수집 대상, RESPONSE_TIME(응답 지연)은 검사 결과의 응답 시간으로 판정한다.
 */
public enum MetricType {
    CPU,
    MEMORY,
    DISK,
    RESPONSE_TIME;

    /** 자원 수집기가 읽는 세 지표(응답 지연 제외). */
    public boolean isResource() {
        return this != RESPONSE_TIME;
    }
}
