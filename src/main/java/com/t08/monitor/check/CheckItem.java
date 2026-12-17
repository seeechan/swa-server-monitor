package com.t08.monitor.check;

import com.t08.monitor.contract.HttpOutcome;

/**
 * 검사 항목 인터페이스(확장점, D6). 현재 구현은 HttpChecker 하나. 다중 URL은 확장 설계로 남긴다.
 */
public interface CheckItem {
    HttpOutcome probe(String url, int timeoutMs);
}
