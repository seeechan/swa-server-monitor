package com.t08.monitor.incident;

import com.t08.monitor.contract.EndReason;
import com.t08.monitor.contract.FailureCause;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * 장애 이력(개념 모델). 장애 이력 관리 파티션 소유. 확정 시각 = 발생 시각, 확정 원인("추정").
 * 진행 중(종료 시각 없음)은 서버당 최대 1건(DC-06, 부분 유니크 인덱스로 이중 보장).
 */
@Entity
@Table(name = "incident")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "server_id", nullable = false)
    private Long serverId;

    @Column(name = "confirmed_at", nullable = false)
    private Instant confirmedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private FailureCause cause;

    @Column(name = "cause_code")
    private Integer causeCode;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "end_reason", length = 20)
    private EndReason endReason;

    protected Incident() {}

    public Incident(long serverId, Instant confirmedAt, FailureCause cause, Integer causeCode) {
        this.serverId = serverId;
        this.confirmedAt = confirmedAt;
        this.cause = cause;
        this.causeCode = causeCode;
    }

    /** 종료 시각·종료 사유 기록(B-6.6.1, E-1.2.1). */
    public void close(Instant endedAt, EndReason reason) {
        this.endedAt = endedAt;
        this.endReason = reason;
    }

    public Long id() { return id; }
    public Long serverId() { return serverId; }
    public Instant confirmedAt() { return confirmedAt; }
    public FailureCause cause() { return cause; }
    public Integer causeCode() { return causeCode; }
    public Instant endedAt() { return endedAt; }
    public EndReason endReason() { return endReason; }
}
