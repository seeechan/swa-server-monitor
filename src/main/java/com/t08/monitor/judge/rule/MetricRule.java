package com.t08.monitor.judge.rule;

import com.t08.monitor.contract.CheckResult;
import com.t08.monitor.contract.CheckSnapshot;
import com.t08.monitor.contract.MetricVerdict;

/**
 * 지표 판정 규칙(확장점, D9). 이번 회차 검사 결과(cr)와 고정 기준(snap)만 받아 지표 하나의 상태를 돌려준다(B-6.3).
 * 규칙을 추가하려면 이 인터페이스의 구현(@Component)을 하나 더 두면 되고, 기존 코드는 바뀌지 않는다(QAS-03).
 */
public interface MetricRule {
    MetricVerdict evaluate(CheckResult cr, CheckSnapshot snap);
}
