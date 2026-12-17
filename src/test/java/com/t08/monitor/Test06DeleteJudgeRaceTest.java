package com.t08.monitor;

import com.t08.monitor.check.CheckScheduler;
import com.t08.monitor.contract.*;
import com.t08.monitor.incident.Incident;
import com.t08.monitor.incident.IncidentRepository;
import com.t08.monitor.judge.ServerStatusRepository;
import com.t08.monitor.judge.StatusJudge;
import com.t08.monitor.support.IntegrationTest;
import com.t08.monitor.target.ServerLookup;
import com.t08.monitor.target.ServerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TEST-06 (삭제·판정 경합). 같은 서버의 삭제와 판정 저장을 겹쳐 두 반영 순서를 각각 시험한다.
 * 두 트랜잭션 모두 서버 행을 FOR UPDATE로 먼저 잠그므로 직렬화되고, 먼저 반영된 쪽에 따라 결과가 갈린다.
 * 합격: 삭제가 먼저면 해당 회차 결과 폐기. 판정이 먼저면 결과 보존 후 진행 중 이력을 모니터링 중단으로 종료.
 */
class Test06DeleteJudgeRaceTest extends IntegrationTest {

    @Autowired ServerRegistry registry;
    @Autowired ServerLookup serverLookup;
    @Autowired StatusJudge statusJudge;
    @Autowired ServerStatusRepository statuses;
    @Autowired IncidentRepository incidents;
    @MockitoBean CheckScheduler checkScheduler;

    private long warnedServer() {
        long id = registry.register("s", "http://race-" + System.nanoTime(), ServerOptions.empty()).id();
        CheckSnapshot snap = serverLookup.snapshot(id).orElseThrow();
        statusJudge.judge(id, failureCr(id), snap); // 실패1 → 주의
        statusJudge.judge(id, failureCr(id), snap); // 실패2 → 주의(연속 실패 2)
        return id;
    }

    private CheckResult failureCr(long id) {
        return new CheckResult(id, HttpOutcome.failure(FailureCause.ERROR_RESPONSE, 50, 500),
                Readings.notCollected(), Instant.now());
    }

    private Thread run(Runnable r) {
        Thread t = new Thread(r);
        t.start();
        return t;
    }

    @Test
    void 삭제가_먼저_반영되면_그_회차_결과를_폐기한다() throws Exception {
        long id = warnedServer();
        CheckSnapshot snap = serverLookup.snapshot(id).orElseThrow();
        CheckResult thirdFailure = failureCr(id); // 저장되면 장애 확정이 될 회차

        run(() -> registry.deactivate(id)).join();        // 삭제 먼저 반영(비활성, 진행 중 이력 없어 종료 대상 없음)
        run(() -> statusJudge.judge(id, thirdFailure, snap)).join(); // 비활성이라 저장 없이 종료

        assertThat(statuses.findByServerId(id).orElseThrow().state()).isEqualTo(ServerState.WARNING); // 장애로 안 바뀜
        assertThat(incidents.findByServerIdOrderByConfirmedAtDesc(id)).isEmpty(); // 새 이력 없음
    }

    @Test
    void 판정이_먼저_반영되면_결과_보존_후_삭제가_진행중_이력을_모니터링_중단으로_종료() throws Exception {
        long id = warnedServer();
        CheckSnapshot snap = serverLookup.snapshot(id).orElseThrow();
        CheckResult thirdFailure = failureCr(id); // 장애 확정 회차

        run(() -> statusJudge.judge(id, thirdFailure, snap)).join(); // 판정 먼저: 장애 확정 + 진행 중 이력 생성
        run(() -> registry.deactivate(id)).join();                   // 삭제: 진행 중 이력을 모니터링 중단으로 종료

        assertThat(statuses.findByServerId(id).orElseThrow().state()).isEqualTo(ServerState.FAILURE);
        List<Incident> all = incidents.findByServerIdOrderByConfirmedAtDesc(id);
        assertThat(all).hasSize(1);
        assertThat(all.get(0).endedAt()).isNotNull();
        assertThat(all.get(0).endReason()).isEqualTo(EndReason.MONITORING_STOPPED);
    }
}
