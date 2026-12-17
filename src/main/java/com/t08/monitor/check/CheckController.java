package com.t08.monitor.check;

import com.t08.monitor.contract.CheckResult;
import com.t08.monitor.contract.CheckSnapshot;
import com.t08.monitor.contract.CollectMode;
import com.t08.monitor.contract.HttpOutcome;
import com.t08.monitor.contract.Readings;
import com.t08.monitor.judge.StatusJudge;
import com.t08.monitor.target.ServerLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 검사·수집 파티션 입구이자 Controller(D3·D4). runCheck의 1~6을 조율한다(협력 A).
 * 검사 결과(cr)만 내보내고 판정 규칙을 모른다(Low Coupling, Maintain existing interfaces).
 * 트랜잭션은 열지 않는다 — 판정 회차 트랜잭션은 StatusJudge.judge가 연다(QAS-02).
 */
@Component
public class CheckController {

    private static final Logger log = LoggerFactory.getLogger(CheckController.class);

    private final ServerLookup serverLookup;
    private final CheckItem httpChecker;
    private final StatusJudge statusJudge;
    private final Map<CollectMode, ResourceMetricsCollector> collectors;

    public CheckController(ServerLookup serverLookup, CheckItem httpChecker, StatusJudge statusJudge,
                           List<ResourceMetricsCollector> collectorList) {
        this.serverLookup = serverLookup;
        this.httpChecker = httpChecker;
        this.statusJudge = statusJudge;
        // 수집기 목록을 CollectMode로 색인(Map<CollectMode, 수집기>). 수집기를 추가해도 분기가 늘지 않는다.
        Map<CollectMode, ResourceMetricsCollector> map = new EnumMap<>(CollectMode.class);
        for (ResourceMetricsCollector c : collectorList) {
            map.put(c.mode(), c);
        }
        this.collectors = map;
    }

    /** 한 서버의 한 회차 검사(UC1). 스케줄러가 서버별 주기마다 부른다. */
    public void runCheck(long serverId) {
        if (!serverLookup.isActive(serverId)) {        // A-1, UC1 2a
            return;
        }
        CheckSnapshot snap = serverLookup.snapshot(serverId).orElse(null); // A-2 (고정, D7)
        if (snap == null) {
            return; // 그 사이 삭제됨
        }

        HttpOutcome http = httpChecker.probe(snap.url(), snap.httpTimeoutMs()); // A-3 (Bound execution times)

        ResourceMetricsCollector collector = collectors.getOrDefault(
                snap.collectSpec().mode(), collectors.get(CollectMode.NONE));
        Readings readings = collector.collect(snap.collectSpec()); // A-4 (Polymorphism)

        CheckResult cr = new CheckResult(serverId, http, readings, Instant.now()); // A-5

        try {
            statusJudge.judge(serverId, cr, snap);     // A-6
        } catch (Exception e) {
            // 회차 판정 저장 실패. 롤백은 judge 트랜잭션이 하고, 여기서는 재시도하지 않는다(QAS-02).
            log.error("JUDGE_SAVE_FAILED serverId={} cause={}", serverId, e.toString());
        }
    }
}
