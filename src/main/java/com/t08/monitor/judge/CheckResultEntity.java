package com.t08.monitor.judge;

import com.t08.monitor.contract.FailureCause;
import com.t08.monitor.contract.HttpResult;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 검사 결과의 영속 엔티티(judge 소유). 파티션 경계를 건너는 값은 contract.CheckResult이고,
 * judge는 그 값을 읽어 이 엔티티로 저장한다(D10 준수). 측정값 3건을 함께 담는다(연관 1-3).
 */
@Entity
@Table(name = "check_result")
public class CheckResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "server_id", nullable = false)
    private Long serverId;

    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "http_result", nullable = false, length = 20)
    private HttpResult httpResult;

    @Column(name = "response_time_ms")
    private Long responseTimeMs;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure_cause", length = 30)
    private FailureCause failureCause;

    @Column(name = "http_status_code")
    private Integer httpStatusCode;

    @Column(name = "unavailable_reason", length = 300)
    private String unavailableReason;

    @OneToMany(mappedBy = "checkResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<MeasurementEntity> measurements = new ArrayList<>();

    protected CheckResultEntity() {}

    public CheckResultEntity(long serverId, Instant collectedAt, HttpResult httpResult,
                             Long responseTimeMs, FailureCause failureCause,
                             Integer httpStatusCode, String unavailableReason) {
        this.serverId = serverId;
        this.collectedAt = collectedAt;
        this.httpResult = httpResult;
        this.responseTimeMs = responseTimeMs;
        this.failureCause = failureCause;
        this.httpStatusCode = httpStatusCode;
        this.unavailableReason = unavailableReason;
    }

    public void addMeasurement(MeasurementEntity m) {
        m.attachTo(this);
        measurements.add(m);
    }

    public Long id() { return id; }
    public Instant collectedAt() { return collectedAt; }
    public HttpResult httpResult() { return httpResult; }
    public Long responseTimeMs() { return responseTimeMs; }
    public FailureCause failureCause() { return failureCause; }
    public Integer httpStatusCode() { return httpStatusCode; }
    public String unavailableReason() { return unavailableReason; }
    public List<MeasurementEntity> measurements() { return measurements; }
}
