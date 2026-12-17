package com.t08.monitor.target;

import com.t08.monitor.contract.MetricType;
import jakarta.persistence.*;

/**
 * 주의 기준(개념 모델). 서버별 지표 임계값. Server에 딸린다(C-1.2.1, D-1.2.1).
 * 같은 파티션(target) 안의 엔티티이므로 Server와 @ManyToOne으로 잇는다.
 */
@Entity
@Table(name = "alert_criterion")
public class AlertCriterion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "server_id", nullable = false)
    private Server server;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MetricType metric;

    @Column(nullable = false)
    private double threshold;

    protected AlertCriterion() {}

    AlertCriterion(Server server, MetricType metric, double threshold) {
        this.server = server;
        this.metric = metric;
        this.threshold = threshold;
    }

    MetricType metric() {
        return metric;
    }

    double threshold() {
        return threshold;
    }

    void setThreshold(double value) {
        this.threshold = value;
    }
}
