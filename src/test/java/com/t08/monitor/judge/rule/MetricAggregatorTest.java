package com.t08.monitor.judge.rule;

import com.t08.monitor.contract.MetricState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** UNIT: 지표 합산 기준(D9). 우선순위 WARNING > NORMAL > UNAVAILABLE > NOT_APPLICABLE. */
class MetricAggregatorTest {

    @Test
    void 하나라도_주의면_주의() {
        assertThat(MetricAggregator.combine(List.of(MetricState.NORMAL, MetricState.WARNING)))
                .isEqualTo(MetricState.WARNING);
    }

    @Test
    void 주의없고_하나라도_정상이면_정상() {
        assertThat(MetricAggregator.combine(List.of(MetricState.NORMAL, MetricState.NOT_APPLICABLE)))
                .isEqualTo(MetricState.NORMAL);
    }

    @Test
    void 정상주의없고_검사불가있으면_검사불가() {
        assertThat(MetricAggregator.combine(List.of(MetricState.UNAVAILABLE, MetricState.NOT_APPLICABLE)))
                .isEqualTo(MetricState.UNAVAILABLE);
    }

    @Test
    void 나머지는_해당없음() {
        assertThat(MetricAggregator.combine(List.of(MetricState.NOT_APPLICABLE)))
                .isEqualTo(MetricState.NOT_APPLICABLE);
    }
}
