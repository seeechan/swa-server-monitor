package com.t08.monitor.contract;

/**
 * 검사 일정 등록·재등록·취소 요청 이벤트(허용 경로 ⑤). 대상·설정이 발행하고 검사·수집이 커밋 후 받는다.
 * 이벤트를 contract 값으로 두어 target↔check의 직접 클래스 의존을 피한다(계획서 3.3, 결정).
 */
public final class ScheduleEvents {
    private ScheduleEvents() {}

    /** 등록 커밋 후 일정 등록(C-1.4). */
    public record ServerRegistered(long serverId, int periodMs) {}

    /** 검사 주기 변경 커밋 후 일정 재등록(D-1.3). */
    public record ServerRescheduled(long serverId, int periodMs) {}

    /** 삭제 커밋 후 일정 취소(E-1.3). */
    public record ServerDeactivated(long serverId) {}
}
