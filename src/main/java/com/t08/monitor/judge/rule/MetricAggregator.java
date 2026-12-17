package com.t08.monitor.judge.rule;

import com.t08.monitor.contract.MetricState;

import java.util.Collection;

/**
 * 같은 지표에 규칙이 여럿일 때의 합산 기준(D9, 중간보고서 "주요 설계 결정" 끝).
 * 하나라도 주의면 주의, (주의 없고) 하나라도 정상이면 정상, (정상·주의 없고) 검사 불가 있으면 검사 불가, 나머지는 해당 없음.
 * 우선순위: WARNING > NORMAL > UNAVAILABLE > NOT_APPLICABLE.
 */
public final class MetricAggregator {
    private MetricAggregator() {}

    public static MetricState combine(Collection<MetricState> states) {
        boolean warning = false, normal = false, unavailable = false;
        for (MetricState s : states) {
            switch (s) {
                case WARNING -> warning = true;
                case NORMAL -> normal = true;
                case UNAVAILABLE -> unavailable = true;
                case NOT_APPLICABLE -> { }
            }
        }
        if (warning) return MetricState.WARNING;
        if (normal) return MetricState.NORMAL;
        if (unavailable) return MetricState.UNAVAILABLE;
        return MetricState.NOT_APPLICABLE;
    }
}
