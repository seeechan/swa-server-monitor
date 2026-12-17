package com.t08.monitor.judge;

import com.t08.monitor.contract.CollectResult;
import com.t08.monitor.contract.MetricType;
import jakarta.persistence.*;

/** 지표 측정값의 영속 엔티티(judge 소유). DC-04: value는 MEASURED일 때만(아니면 NULL). */
@Entity
@Table(name = "measurement")
public class MeasurementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "check_result_id", nullable = false)
    private CheckResultEntity checkResult;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MetricType metric;

    @Enumerated(EnumType.STRING)
    @Column(name = "collect_result", nullable = false, length = 20)
    private CollectResult collectResult;

    @Column
    private Double value;

    @Column(length = 300)
    private String reason;

    protected MeasurementEntity() {}

    public MeasurementEntity(MetricType metric, CollectResult collectResult, Double value, String reason) {
        this.metric = metric;
        this.collectResult = collectResult;
        this.value = value;
        this.reason = reason;
    }

    void attachTo(CheckResultEntity cr) {
        this.checkResult = cr;
    }

    public MetricType metric() { return metric; }
    public CollectResult collectResult() { return collectResult; }
    public Double value() { return value; }
    public String reason() { return reason; }
}
