package com.t08.monitor.contract;

import java.util.EnumMap;
import java.util.Map;

/**
 * 한 회차의 자원 지표(CPU·MEMORY·DISK) 수집 결과 묶음. 응답 지연은 검사 결과의 응답 시간으로 판정하므로 포함하지 않는다.
 * 수집하지 못해도 세 지표를 한 건씩 담는다(연관 "검사 결과 1 - 3 지표 측정값").
 */
public final class Readings {

    private final Map<MetricType, Reading> byMetric;

    private Readings(Map<MetricType, Reading> byMetric) {
        this.byMetric = byMetric;
    }

    public static Readings of(Reading cpu, Reading memory, Reading disk) {
        Map<MetricType, Reading> m = new EnumMap<>(MetricType.class);
        m.put(MetricType.CPU, cpu);
        m.put(MetricType.MEMORY, memory);
        m.put(MetricType.DISK, disk);
        return new Readings(m);
    }

    /** 세 자원 지표를 모두 "수집 대상 아님"으로(NotCollectingCollector, UC1 5b). */
    public static Readings notCollected() {
        return of(Reading.notCollected(MetricType.CPU),
                Reading.notCollected(MetricType.MEMORY),
                Reading.notCollected(MetricType.DISK));
    }

    public Reading reading(MetricType metric) {
        return byMetric.get(metric);
    }
}
