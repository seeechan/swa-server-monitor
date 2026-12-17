package com.t08.monitor.judge;

import com.t08.monitor.contract.HttpResult;
import com.t08.monitor.contract.ServerState;
import com.t08.monitor.contract.Transition;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * 서버 상태(개념 모델). 상태 판정 파티션 소유. HTTP 연속 횟수와 현재 상태를 가지고 상태 전이를 결정한다(B-6.2).
 * applyHttp는 저장소 없이 단위 시험할 수 있다(UNIT: 전이표 전체).
 */
@Entity
@Table(name = "server_status")
public class ServerStatus {

    @Id
    @Column(name = "server_id")
    private Long serverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ServerState state;

    @Column(name = "consecutive_success", nullable = false)
    private int consecutiveSuccess;

    @Column(name = "consecutive_failure", nullable = false)
    private int consecutiveFailure;

    @Column(name = "http_unavailable", nullable = false)
    private boolean httpUnavailable;

    @Column(name = "last_valid_check_at")
    private Instant lastValidCheckAt;

    protected ServerStatus() {}

    public ServerStatus(long serverId, ServerState state) {
        this.serverId = serverId;
        this.state = state;
        this.consecutiveSuccess = 0;
        this.consecutiveFailure = 0;
        this.httpUnavailable = false;
        this.lastValidCheckAt = null;
    }

    /**
     * HTTP 결과로 상태를 전이하고 Transition을 돌려준다(정책 2장 전이표).
     * 판정 불가는 상태·횟수·시각을 유지하고 HTTP 검사 불가 표시만 켠다(DC-03).
     * 유효 결과(성공·실패)는 검사 불가 표시를 지우고 마지막 유효 검사 시각을 갱신한다.
     */
    public Transition applyHttp(HttpResult result, int failThreshold, int recoverThreshold, Instant collectedAt) {
        if (result == HttpResult.UNDETERMINED) {
            this.httpUnavailable = true;   // 상태·횟수·마지막 유효 검사 시각은 그대로
            return Transition.NONE;
        }

        this.httpUnavailable = false;
        this.lastValidCheckAt = collectedAt;

        if (result == HttpResult.SUCCESS) {
            this.consecutiveSuccess++;
            this.consecutiveFailure = 0;
            if (state == ServerState.FAILURE) {
                if (consecutiveSuccess >= recoverThreshold) {
                    this.state = ServerState.NORMAL;
                    return Transition.RECOVERED;
                }
                return Transition.NONE; // 복구 대기
            }
            this.state = ServerState.NORMAL;
            return Transition.NONE;
        }

        // FAILURE
        this.consecutiveFailure++;
        this.consecutiveSuccess = 0;
        if (state == ServerState.FAILURE) {
            return Transition.NONE; // 장애 유지, 연속 성공 0으로
        }
        if (consecutiveFailure >= failThreshold) {
            this.state = ServerState.FAILURE;
            return Transition.CONFIRMED;
        }
        this.state = ServerState.WARNING;
        return Transition.NONE;
    }

    public ServerState state() { return state; }
    public int consecutiveSuccess() { return consecutiveSuccess; }
    public int consecutiveFailure() { return consecutiveFailure; }
    public boolean httpUnavailable() { return httpUnavailable; }
    public Instant lastValidCheckAt() { return lastValidCheckAt; }
    public Long serverId() { return serverId; }
}
