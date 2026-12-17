package com.t08.monitor.incident;

import com.t08.monitor.contract.EndReason;
import com.t08.monitor.contract.FailureCause;
import com.t08.monitor.contract.IncidentView;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 장애 이력 관리 파티션 입구(D3). 장애 확정·복구 전이와 삭제 종료 요청만 받는다(Hide information).
 * 변경 연산은 스스로 트랜잭션을 열지 않고 호출자(판정 회차 또는 서버 삭제)의 트랜잭션 안에서만 동작한다(MANDATORY).
 */
@Component
public class IncidentLog {

    private final IncidentRepository incidents;

    public IncidentLog(IncidentRepository incidents) {
        this.incidents = incidents;
    }

    /** 장애 확정 시 진행 중 이력이 없을 때만 1건 생성(B-6.5.1, DC-06). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void open(long serverId, Instant confirmedAt, FailureCause cause, Integer causeCode) {
        if (incidents.findByServerIdAndEndedAtIsNull(serverId).isEmpty()) {
            incidents.save(new Incident(serverId, confirmedAt, cause, causeCode));
        }
    }

    /** 복구 종료(B-6.6). 진행 중 이력에 종료 시각·사유를 기록한다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void close(long serverId, Instant endedAt, EndReason reason) {
        incidents.findByServerIdAndEndedAtIsNull(serverId)
                .ifPresent(i -> i.close(endedAt, reason));
    }

    /** 서버 삭제 시 진행 중 이력을 모니터링 중단으로 종료(E-1.2). 진행 중 이력이 없으면 아무것도 안 함. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void closeOngoing(long serverId, Instant endedAt, EndReason reason) {
        close(serverId, endedAt, reason);
    }

    /** 장애 이력 조회(G-4). 진행 중 + 종료된 이력을 최신순으로. */
    @Transactional(readOnly = true)
    public List<IncidentView> history(long serverId) {
        return incidents.findByServerIdOrderByConfirmedAtDesc(serverId).stream()
                .map(IncidentLog::toView)
                .toList();
    }

    /** 분석 파티션용 전체 장애 이력 읽기(경로 ⑥, 읽기 전용). AIOps 학습용 정답 레이블의 원천(계획서 8.1). */
    @Transactional(readOnly = true)
    public List<IncidentView> allIncidents() {
        return incidents.findAllByOrderByConfirmedAtAsc().stream().map(IncidentLog::toView).toList();
    }

    private static IncidentView toView(Incident i) {
        return new IncidentView(i.id(), i.serverId(), i.confirmedAt(), i.cause(), i.causeCode(),
                i.endedAt(), i.endReason());
    }

    public Optional<IncidentView> ongoing(long serverId) {
        return incidents.findByServerIdAndEndedAtIsNull(serverId).map(IncidentLog::toView);
    }
}
