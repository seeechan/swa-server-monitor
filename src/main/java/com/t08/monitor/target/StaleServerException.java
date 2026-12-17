package com.t08.monitor.target;

/** 수정·삭제 대상이 이미 삭제됐거나 조회 이후 다른 변경이 반영됨(UC3 1c). 최신 상태를 안내한다. */
public class StaleServerException extends RuntimeException {
    public StaleServerException(long serverId) {
        super("대상 서버가 이미 변경·삭제되었습니다: " + serverId);
    }
}
