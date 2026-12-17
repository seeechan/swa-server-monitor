package com.t08.monitor.contract;

/** 서버 상태 전이 결과. applyHttp가 돌려준다(협력 B 6.2). */
public enum Transition {
    NONE,       // 없음
    CONFIRMED,  // 장애 확정
    RECOVERED   // 복구
}
