package com.t08.monitor.analysis;

import com.t08.monitor.contract.*;
import com.t08.monitor.incident.IncidentLog;
import com.t08.monitor.judge.StatusJudge;
import com.t08.monitor.target.ServerLookup;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 확장 4 — 분석 파티션(계획서 8장, F5 AIOps 준비). 읽기 전용(허용 경로 ⑥). 기존 파티션의 데이터·동작을 바꾸지 않는다.
 * 기존 파티션에 읽기 연산이 1개씩 추가됐다(StatusJudge.resultsBetween, IncidentLog.allIncidents). 판정·이력 로직 수정은 0이다.
 */
@Component
public class AnalysisController {

    private static final Duration DATASET_WINDOW = Duration.ofDays(7); // 원본 보존 기간만큼

    private final StatusJudge statusJudge;      // 경로 ⑥ (resultsBetween)
    private final IncidentLog incidentLog;      // 경로 ⑥ (allIncidents)
    private final ServerLookup serverLookup;    // 경로 ④ (listServers)

    public AnalysisController(StatusJudge statusJudge, IncidentLog incidentLog, ServerLookup serverLookup) {
        this.statusJudge = statusJudge;
        this.incidentLog = incidentLog;
        this.serverLookup = serverLookup;
    }

    /** 장애 1건과 확정 시각 직전 N분의 검사 결과·측정값. */
    public AnalysisWindow incidentWindow(long incidentId, int minutes) {
        IncidentView incident = incidentLog.allIncidents().stream()
                .filter(i -> i.id() == incidentId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("장애 이력 없음: " + incidentId));
        Instant to = incident.confirmedAt();
        Instant from = to.minus(Duration.ofMinutes(minutes));
        List<ResultView> preceding = statusJudge.resultsBetween(incident.serverId(), from, to);
        return new AnalysisWindow(incident, minutes, preceding);
    }

    /** 서버·시각·HTTP·응답·자원 + 레이블(장애 확정 직전 N분 구간이면 1) 데이터셋. */
    public List<DatasetRow> dataset(int minutes, Instant now) {
        List<IncidentView> incidents = incidentLog.allIncidents();
        Instant datasetFrom = now.minus(DATASET_WINDOW);
        List<DatasetRow> rows = new ArrayList<>();
        for (ServerSummary server : serverLookup.listServers()) {
            long sid = server.id();
            for (ResultView r : statusJudge.resultsBetween(sid, datasetFrom, now)) {
                rows.add(new DatasetRow(sid, r.collectedAt(), r.httpResult(), r.responseTimeMs(),
                        value(r, MetricType.CPU), value(r, MetricType.MEMORY), value(r, MetricType.DISK),
                        label(sid, r.collectedAt(), incidents, minutes)));
            }
        }
        return rows;
    }

    private static Double value(ResultView r, MetricType metric) {
        Reading reading = r.readings().get(metric);
        return reading == null ? null : reading.value();
    }

    /** 같은 서버의 어떤 장애 확정 직전 N분 구간 [confirmedAt-minutes, confirmedAt)에 들면 1. */
    private static int label(long serverId, Instant at, List<IncidentView> incidents, int minutes) {
        for (IncidentView inc : incidents) {
            if (inc.serverId() != serverId) continue;
            Instant start = inc.confirmedAt().minus(Duration.ofMinutes(minutes));
            if (!at.isBefore(start) && at.isBefore(inc.confirmedAt())) {
                return 1;
            }
        }
        return 0;
    }
}
