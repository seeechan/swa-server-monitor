package com.t08.monitor.contract;

import java.time.Instant;

/** 장애 이력 한 건(G-4 history, 분석). 확정·종료 시각, 원인("추정"), 종료 사유. */
public record IncidentView(
        long id,
        long serverId,
        Instant confirmedAt,
        FailureCause cause,
        Integer causeCode,
        Instant endedAt,
        EndReason endReason) {

    public boolean ongoing() {
        return endedAt == null;
    }
}
