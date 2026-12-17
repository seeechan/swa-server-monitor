package com.t08.monitor.contract;

import java.time.Instant;

/**
 * 한 회차의 검사 결과 값(cr). 검사·수집이 만들고(협력 A-5) 상태 판정으로 넘겨 저장한다(A-6).
 * 파티션 경계를 건너는 값이므로 contract에 둔다(D10, 파티션 밖으로는 값만 내보낸다).
 * judge는 이 값을 읽어 자기 소유의 영속 엔티티(CheckResultEntity·MeasurementEntity)로 저장한다.
 */
public record CheckResult(long serverId, HttpOutcome http, Readings readings, Instant collectedAt) {

    /** 자원 지표 하나의 측정값(협력 B-6.3.1). 응답 지연은 응답 시간과 HTTP 결과로 규칙이 직접 만든다. */
    public Reading reading(MetricType metric) {
        return readings.reading(metric);
    }
}
