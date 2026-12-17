package com.t08.monitor.contract;

/** 지표별 수집 결과. 정책 1장, DC-04. 수집 방식마다 같은 형식으로 반환한다(QAS-03b). */
public enum CollectResult {
    MEASURED,       // 측정값 있음
    FAILED,         // 수집 실패
    NOT_COLLECTED   // 수집 대상 아님
}
