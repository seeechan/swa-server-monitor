package com.t08.monitor.check;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 서버별 예정·실행 시각을 메모리와 로그에 남긴다(Scheduling policy, QAS-04 검증 자료).
 * TEST-05가 B의 누락 0회·시작 지연 1초 이내를 이 기록으로 확인한다.
 */
@Component
public class ScheduleRecorder {

    private static final Logger log = LoggerFactory.getLogger(ScheduleRecorder.class);

    /** 한 회차의 예정·실행 시각 기록. missed=true면 밀려서 실행하지 않은 회차. */
    public record Tick(Instant expected, Instant actual, boolean missed) {
        public long startDelayMs() {
            return Duration.between(expected, actual).toMillis();
        }
    }

    private final Map<Long, List<Tick>> ticks = new ConcurrentHashMap<>();

    public void recordRun(long serverId, Instant expected, Instant actual) {
        ticks.computeIfAbsent(serverId, k -> new CopyOnWriteArrayList<>())
                .add(new Tick(expected, actual, false));
        log.info("CHECK_RUN serverId={} expected={} actual={} delayMs={}",
                serverId, expected, actual, Duration.between(expected, actual).toMillis());
    }

    public void recordMissed(long serverId, Instant expected, Instant actual) {
        ticks.computeIfAbsent(serverId, k -> new CopyOnWriteArrayList<>())
                .add(new Tick(expected, actual, true));
        log.warn("MISSED serverId={} expected={} actual={} (밀린 회차는 다시 실행하지 않음)",
                serverId, expected, actual);
    }

    public List<Tick> ticks(long serverId) {
        return List.copyOf(ticks.getOrDefault(serverId, List.of()));
    }

    public long runCount(long serverId) {
        return ticks(serverId).stream().filter(t -> !t.missed()).count();
    }

    public long missedCount(long serverId) {
        return ticks(serverId).stream().filter(Tick::missed).count();
    }

    public void clear() {
        ticks.clear();
    }
}
