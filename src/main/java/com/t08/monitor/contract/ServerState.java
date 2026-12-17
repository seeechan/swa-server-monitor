package com.t08.monitor.contract;

/** 서버 상태(HTTP 결과로만 결정). 정책 2장, DC-01. */
public enum ServerState {
    WAITING_FIRST, // 첫 검사 대기
    NORMAL,        // 정상
    WARNING,       // 주의(HTTP 장애 의심)
    FAILURE        // 장애
}
