package com.t08.monitor.check;

import com.t08.monitor.contract.CollectMode;
import com.t08.monitor.contract.CollectSpec;
import com.t08.monitor.contract.Readings;
import org.springframework.stereotype.Component;

/**
 * "수집 안 함" 구현(D6). 분기(if) 대신 구현 하나로 둔다 → CheckController에 수집 방식 분기가 없다(QAS-03b).
 * 세 자원 지표를 모두 "수집 대상 아님"으로 담아 넘긴다(UC1 5b).
 */
@Component
public class NotCollectingCollector implements ResourceMetricsCollector {

    @Override
    public CollectMode mode() {
        return CollectMode.NONE;
    }

    @Override
    public Readings collect(CollectSpec spec) {
        return Readings.notCollected();
    }
}
