package com.t08.monitor.judge;

import com.t08.monitor.contract.MetricType;

import java.io.Serializable;
import java.util.Objects;

/** metric_status 복합 키(server_id, metric). */
public class MetricStatusId implements Serializable {
    private Long serverId;
    private MetricType metric;

    public MetricStatusId() {}

    public MetricStatusId(Long serverId, MetricType metric) {
        this.serverId = serverId;
        this.metric = metric;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MetricStatusId that)) return false;
        return Objects.equals(serverId, that.serverId) && metric == that.metric;
    }

    @Override
    public int hashCode() {
        return Objects.hash(serverId, metric);
    }
}
