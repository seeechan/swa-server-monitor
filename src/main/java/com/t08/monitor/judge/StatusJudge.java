package com.t08.monitor.judge;

import com.t08.monitor.contract.*;
import com.t08.monitor.incident.IncidentLog;
import com.t08.monitor.judge.rule.MetricAggregator;
import com.t08.monitor.judge.rule.MetricRule;
import com.t08.monitor.target.ServerLookup;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * 상태 판정 파티션 입구(D3). 판정 회차 트랜잭션을 연다(QAS-02). 판정 규칙은 여기 모은다(QAS-03).
 * 수집 방식을 모르므로 CollectSpec·CollectMode를 참조하지 않는다(QAS-03b, snap의 임계값·횟수만 읽는다).
 */
@Component
public class StatusJudge {

    private final ServerLookup serverLookup;
    private final List<MetricRule> rules;
    private final IncidentLog incidentLog;
    private final ServerStatusRepository statuses;
    private final MetricStatusRepository metricStatuses;
    private final CheckResultRepository checkResults;

    public StatusJudge(ServerLookup serverLookup, List<MetricRule> rules, IncidentLog incidentLog,
                       ServerStatusRepository statuses, MetricStatusRepository metricStatuses,
                       CheckResultRepository checkResults) {
        this.serverLookup = serverLookup;
        this.rules = rules;
        this.incidentLog = incidentLog;
        this.statuses = statuses;
        this.metricStatuses = metricStatuses;
        this.checkResults = checkResults;
    }

    /** 등록 시 초기 상태 생성(경로 ③, C-1.3). 첫 검사 대기 + 지표 해당 없음. 등록 트랜잭션 안에서 실행된다. */
    @Transactional
    public void initialize(long serverId) {
        statuses.save(new ServerStatus(serverId, ServerState.WAITING_FIRST));
        for (MetricType m : MetricType.values()) {
            metricStatuses.save(new MetricStatus(serverId, m, MetricState.NOT_APPLICABLE));
        }
    }

    /**
     * 판정 회차(협력 B, UC2). 한 트랜잭션으로 상태·지표·이력·검사 결과를 저장한다(QAS-02).
     * 저장 중 오류가 나면 전체가 롤백된다(TEST-02). 재시도는 CheckController에서 하지 않는다.
     */
    @Transactional
    public void judge(long serverId, CheckResult cr, CheckSnapshot snap) {
        // 6.1 서버 행 잠금 + 활성 확인(경로 ①). 비활성이면 저장 없이 종료(UC2 2a).
        if (!serverLookup.lockAndCheckActive(serverId)) {
            return;
        }

        // 6.2 HTTP 결과로 서버 상태 전이
        ServerStatus status = statuses.findByServerId(serverId)
                .orElseThrow(() -> new IllegalStateException("서버 상태가 초기화되지 않음: " + serverId));
        Transition transition = status.applyHttp(
                cr.http().result(), snap.failThreshold(), snap.recoverThreshold(), cr.collectedAt());

        // 6.3~6.4 지표 판정: 규칙 결과를 지표별로 모아 합산해 한 번만 기록
        Map<MetricType, List<MetricState>> byMetric = new EnumMap<>(MetricType.class);
        for (MetricRule rule : rules) {
            MetricVerdict v = rule.evaluate(cr, snap);
            byMetric.computeIfAbsent(v.metric(), k -> new ArrayList<>()).add(v.state());
        }
        byMetric.forEach((metric, states) -> {
            MetricState combined = MetricAggregator.combine(states);
            metricStatuses.findByServerIdAndMetric(serverId, metric)
                    .ifPresent(ms -> ms.update(combined));
        });

        // 6.5·6.6 장애 이력: 전이가 있을 때만
        if (transition == Transition.CONFIRMED) {
            incidentLog.open(serverId, cr.collectedAt(), cr.http().failureCause(), cr.http().httpStatusCode());
        } else if (transition == Transition.RECOVERED) {
            incidentLog.close(serverId, cr.collectedAt(), EndReason.RECOVERED);
        }

        // 검사 결과·측정값 저장(일괄 커밋). 저장 중 오류 주입 지점(TEST-02).
        checkResults.save(toEntity(cr));
    }

    private static CheckResultEntity toEntity(CheckResult cr) {
        HttpOutcome http = cr.http();
        Long responseMs = http.elapsedMs();
        CheckResultEntity entity = new CheckResultEntity(
                cr.serverId(), cr.collectedAt(), http.result(),
                responseMs, http.failureCause(), http.httpStatusCode(), http.unavailableReason());
        for (MetricType m : new MetricType[]{MetricType.CPU, MetricType.MEMORY, MetricType.DISK}) {
            Reading r = cr.reading(m);
            entity.addMeasurement(new MeasurementEntity(m, r.result(), r.value(), r.reason()));
        }
        return entity;
    }

    /** 현재 상태 조회(G-2). */
    @Transactional(readOnly = true)
    public StatusView currentStatus(long serverId) {
        ServerStatus status = statuses.findByServerId(serverId)
                .orElseThrow(() -> new IllegalStateException("서버 상태 없음: " + serverId));
        Map<MetricType, MetricState> metricStates = new EnumMap<>(MetricType.class);
        for (MetricStatus ms : metricStatuses.findByServerId(serverId)) {
            metricStates.put(ms.metric(), ms.state());
        }
        return new StatusView(status.state(), status.httpUnavailable(), status.lastValidCheckAt(), metricStates);
    }

    /** 최근 검사 결과 50건(G-3). */
    @Transactional(readOnly = true)
    public List<ResultView> recentResults(long serverId, int limit) {
        return checkResults.findByServerIdOrderByCollectedAtDesc(serverId, PageRequest.of(0, limit)).stream()
                .map(StatusJudge::toResultView)
                .toList();
    }

    /** 장애 직전 N분 등 기간 조회(분석 파티션, 경로 ⑥, 읽기 전용). */
    @Transactional(readOnly = true)
    public List<ResultView> resultsBetween(long serverId, Instant from, Instant to) {
        return checkResults.findByServerIdAndCollectedAtBetweenOrderByCollectedAtAsc(serverId, from, to).stream()
                .map(StatusJudge::toResultView)
                .toList();
    }

    private static ResultView toResultView(CheckResultEntity e) {
        Map<MetricType, Reading> readings = new EnumMap<>(MetricType.class);
        for (MeasurementEntity m : e.measurements()) {
            readings.put(m.metric(), new Reading(m.metric(), m.collectResult(), m.value(), m.reason()));
        }
        return new ResultView(e.collectedAt(), e.httpResult(), e.responseTimeMs(),
                e.failureCause(), e.httpStatusCode(), e.unavailableReason(), readings);
    }
}
