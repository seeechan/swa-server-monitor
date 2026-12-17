package com.t08.monitor.contract;

/** 지표 상태(서버 상태와 별개). 정책 3장, DC-02. */
public enum MetricState {
    NORMAL,          // 정상
    WARNING,         // 주의(지표 임계값 이상)
    UNAVAILABLE,     // 검사 불가(수집 실패)
    NOT_APPLICABLE   // 해당 없음(수집 대상 아님/첫 검사 전/HTTP 실패·판정불가 회차의 응답 지연)
}
