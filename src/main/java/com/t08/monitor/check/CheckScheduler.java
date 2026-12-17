package com.t08.monitor.check;

import com.t08.monitor.contract.ScheduleEvents;
import com.t08.monitor.contract.ServerSummary;
import com.t08.monitor.target.ServerLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

/**
 * 검사 일정 관리(QAS-04). 서버마다 scheduleAtFixedRate로 고정 주기 작업을 건다.
 * 같은 작업은 겹쳐 실행되지 않아 서버 내 순차가 보장되고, 다른 서버 작업은 풀에서 독립 실행된다.
 * 일정 등록·재등록·취소는 대상·설정의 커밋 후 이벤트로 받는다(허용 경로 ⑤, 3.3).
 */
@Component
public class CheckScheduler {

    private static final Logger log = LoggerFactory.getLogger(CheckScheduler.class);

    private final TaskScheduler scheduler;
    private final CheckController checkController;
    private final ScheduleRecorder recorder;
    private final ServerLookup serverLookup;
    private final Map<Long, ScheduledFuture<?>> futures = new ConcurrentHashMap<>();

    @Value("${monitor.scheduler.schedule-on-startup:true}")
    private boolean scheduleOnStartup;

    public CheckScheduler(TaskScheduler checkTaskScheduler, CheckController checkController,
                          ScheduleRecorder recorder, ServerLookup serverLookup) {
        this.scheduler = checkTaskScheduler;
        this.checkController = checkController;
        this.recorder = recorder;
        this.serverLookup = serverLookup;
    }

    /** 첫 예정 시각을 명시해 등록(테스트에서 A·B 예정 시각을 겹치게 둘 때 쓴다, QAS-04). */
    public synchronized void scheduleAt(long serverId, int periodMs, Instant firstExpected) {
        unschedule(serverId);
        ServerCheckTask task = new ServerCheckTask(serverId, periodMs, firstExpected);
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(task, firstExpected, Duration.ofMillis(periodMs));
        futures.put(serverId, future);
        log.info("SCHEDULE serverId={} periodMs={} firstExpected={}", serverId, periodMs, firstExpected);
    }

    public void schedule(long serverId, int periodMs) {
        scheduleAt(serverId, periodMs, Instant.now().plusMillis(periodMs));
    }

    public synchronized void unschedule(long serverId) {
        ScheduledFuture<?> f = futures.remove(serverId);
        if (f != null) {
            f.cancel(false);
            log.info("UNSCHEDULE serverId={}", serverId);
        }
    }

    // ── 허용 경로 ⑤: 대상·설정의 커밋 후 이벤트 ──────────────────────────────

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRegistered(ScheduleEvents.ServerRegistered e) {
        schedule(e.serverId(), e.periodMs());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRescheduled(ScheduleEvents.ServerRescheduled e) {
        schedule(e.serverId(), e.periodMs());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDeactivated(ScheduleEvents.ServerDeactivated e) {
        unschedule(e.serverId());
    }

    /** 앱 시작 시 활성 서버 전체를 일정에 등록한다(계획서 3.6). */
    @EventListener(ApplicationReadyEvent.class)
    public void scheduleAllActive() {
        if (!scheduleOnStartup) {
            return;
        }
        for (long serverId : serverLookup.activeServerIds()) {
            serverLookup.find(serverId).ifPresent(s -> schedule(s.id(), s.periodMs()));
        }
    }

    /** 한 서버의 주기 검사 작업. 예정 시각(expected)을 들고 실행마다 period만큼 증가시킨다. */
    private final class ServerCheckTask implements Runnable {
        private final long serverId;
        private final int periodMs;
        private volatile Instant expected;

        ServerCheckTask(long serverId, int periodMs, Instant firstExpected) {
            this.serverId = serverId;
            this.periodMs = periodMs;
            this.expected = firstExpected;
        }

        @Override
        public void run() {
            Instant now = Instant.now();
            long lateMs = Duration.between(expected, now).toMillis();
            if (lateMs >= periodMs) {
                // 한 주기 이상 밀린 회차: 실행하지 않고 로그만(밀린 회차 연속 실행 방지, Scheduling policy).
                recorder.recordMissed(serverId, expected, now);
                expected = expected.plusMillis(periodMs);
                return;
            }
            recorder.recordRun(serverId, expected, now);
            expected = expected.plusMillis(periodMs);
            try {
                checkController.runCheck(serverId);
            } catch (Exception e) {
                log.error("runCheck 실패 serverId={} cause={}", serverId, e.toString());
            }
        }
    }
}
