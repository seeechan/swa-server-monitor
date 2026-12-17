package com.t08.monitor.contract;

import java.time.Instant;

/**
 * 모델 학습용 데이터셋 한 행(계획서 8.2). label=1이면 장애 확정 직전 N분 구간, 아니면 0.
 * 장애 이력(QAS-01·DC-06으로 중복 없이 정확히 남긴 것)이 정답 레이블이 된다.
 */
public record DatasetRow(
        long serverId,
        Instant collectedAt,
        HttpResult httpResult,
        Long responseTimeMs,
        Double cpu,
        Double memory,
        Double disk,
        int label) {
}
