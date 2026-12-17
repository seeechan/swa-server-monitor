package com.t08.monitor.target;

/** 같은 URL의 활성 서버가 이미 있음(UC3 4b, DC-10). "중복 대상"으로 안내한다. */
public class DuplicateUrlException extends RuntimeException {
    public DuplicateUrlException(String url) {
        super("이미 등록된 활성 대상 URL입니다: " + url);
    }
}
