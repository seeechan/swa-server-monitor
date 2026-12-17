package com.t08.monitor.contract;

/**
 * 자원 수집 방식. 기본 LOCAL/NONE 두 가지(확장 시 선택지 추가).
 * judge 파티션은 이 열거형을 참조하지 않는다(QAS-03b, 계획서 3.5·ArchUnit).
 */
public enum CollectMode {
    LOCAL,        // 로컬 수집
    NONE,         // 수집 안 함
    REMOTE_AGENT  // 원격 경량 에이전트(Pull) — 확장 2(QAS-03b). 값 형식 확장일 뿐 판정은 모른다.
}
