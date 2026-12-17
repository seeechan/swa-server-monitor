package com.t08.monitor.judge;

import com.t08.monitor.contract.MetricState;
import com.t08.monitor.contract.MetricType;
import jakarta.persistence.*;

/**
 * 지표 상태(개념 모델). 상태 판정 파티션 소유. 받은 상태를 기록만 한다(D9, B-6.4).
 * 등록 직후 첫 검사 전에는 해당 없음이다(DC-02).
 */
@Entity
@Table(name = "metric_status")
@IdClass(MetricStatusId.class)
public class MetricStatus {

    @Id
    @Column(name = "server_id")
    private Long serverId;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private MetricType metric;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MetricState state;

    protected MetricStatus() {}

    public MetricStatus(long serverId, MetricType metric, MetricState state) {
        this.serverId = serverId;
        this.metric = metric;
        this.state = state;
    }

    public void update(MetricState state) {
        this.state = state;
    }

    public MetricType metric() { return metric; }
    public MetricState state() { return state; }
}
