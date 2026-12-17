package com.t08.monitor.check;

import com.t08.monitor.contract.CollectMode;
import com.t08.monitor.contract.CollectSpec;
import com.t08.monitor.contract.Readings;

/**
 * 자원 수집 인터페이스(확장점, D6, QAS-03b). 수집 방식마다 같은 형식(Readings)으로 지표별 수집 결과를 반환한다.
 * 회차 설정(CollectSpec)을 통째로 받아, 로컬은 디스크 경로를, 원격 에이전트는 접속 설정을 읽는다.
 * (확장 2에서 collect가 CollectSpec을 받도록 바뀌었지만 이는 검사·수집 파티션 내부 변경이고 판정·이력은 그대로다.)
 */
public interface ResourceMetricsCollector {

    CollectMode mode();

    Readings collect(CollectSpec spec);
}
