package com.t08.monitor.target;

import java.util.List;

/** 서버 등록·수정 입력 검증 실패(UC3 4a, DC-11). 고칠 항목을 메시지로 담는다. */
public class ServerValidationException extends RuntimeException {
    private final List<String> errors;

    public ServerValidationException(List<String> errors) {
        super(String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() {
        return errors;
    }
}
