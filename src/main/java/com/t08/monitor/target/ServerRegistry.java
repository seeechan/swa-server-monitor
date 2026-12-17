package com.t08.monitor.target;

import com.t08.monitor.contract.ScheduleEvents;
import com.t08.monitor.contract.ServerOptions;
import com.t08.monitor.contract.ServerSummary;
import com.t08.monitor.incident.IncidentLog;
import com.t08.monitor.judge.StatusJudge;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import com.t08.monitor.contract.EndReason;

/**
 * 대상·설정 관리 파티션 입구(D3·D5). 서버를 만들고(Creator) 활성 서버 중 URL 중복을 검사한다(Information Expert).
 * 등록 = 한 트랜잭션(C): 중복 검사 → Server·AlertCriterion 생성 → StatusJudge.initialize(③).
 * 일정 등록·재등록·취소는 커밋 후 이벤트로 검사·수집에 알린다(⑤, 3.3).
 */
@Component
public class ServerRegistry {

    private final ServerRepository servers;
    private final StatusJudge statusJudge;
    private final IncidentLog incidentLog;
    private final ApplicationEventPublisher events;

    public ServerRegistry(ServerRepository servers, StatusJudge statusJudge,
                          IncidentLog incidentLog, ApplicationEventPublisher events) {
        this.servers = servers;
        this.statusJudge = statusJudge;
        this.incidentLog = incidentLog;
        this.events = events;
    }

    /** 신규 등록(C-1). 커밋 후 일정 등록(C-1.4). */
    @Transactional
    public ServerSummary register(String name, String url, ServerOptions options) {
        if (hasActiveUrl(url)) {                       // C-1.1 (UC3 4b)
            throw new DuplicateUrlException(url);
        }
        Server server = new Server(name, url, options); // C-1.2 (검증 DC-11)
        try {
            servers.saveAndFlush(server);              // 부분 유니크 인덱스(DC-10) 즉시 검사
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateUrlException(url);      // 동시 등록 경합 → 중복 대상(4b)
        }
        statusJudge.initialize(server.id());           // C-1.3 (경로 ③)
        events.publishEvent(new ScheduleEvents.ServerRegistered(server.id(), server.periodMs())); // C-1.4 (⑤)
        return server.toSummary();
    }

    /** 수정(D-1). 설정값만 바꾸고 다시 검증한다. 주기가 바뀌면 커밋 후 재등록(D-1.3). */
    @Transactional
    public ServerSummary update(long serverId, ServerOptions changes) {
        Server server = servers.findByIdAndActiveTrue(serverId)
                .orElseThrow(() -> new StaleServerException(serverId)); // 1c
        int oldPeriod = server.periodMs();
        server.applyChanges(changes);                  // D-1.2 (@Version 낙관적 잠금)
        if (server.periodMs() != oldPeriod) {
            events.publishEvent(new ScheduleEvents.ServerRescheduled(serverId, server.periodMs())); // D-1.3 (⑤)
        }
        return server.toSummary();
    }

    /** 삭제 = 비활성 전환(E-1). 서버 행 잠금으로 판정과 직렬화(TEST-06). 커밋 후 일정 취소(E-1.3). */
    @Transactional
    public void deactivate(long serverId) {
        Server server = servers.findByIdForUpdate(serverId)
                .orElseThrow(() -> new StaleServerException(serverId));
        if (!server.isActive()) {
            return; // 이미 삭제됨(1c, 멱등)
        }
        server.deactivate();                           // E-1.1 (DC-09)
        incidentLog.closeOngoing(serverId, Instant.now(), EndReason.MONITORING_STOPPED); // E-1.2 (경로 ②)
        events.publishEvent(new ScheduleEvents.ServerDeactivated(serverId)); // E-1.3 (⑤)
    }

    /** 활성 서버 중 같은 URL이 있는지(C-1.1, D-1.1). 비활성 서버는 대상 아님(UC3 4b). */
    private boolean hasActiveUrl(String url) {
        return servers.existsByUrlAndActiveTrue(url.trim());
    }
}
