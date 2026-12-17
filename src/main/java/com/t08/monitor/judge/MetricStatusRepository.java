package com.t08.monitor.judge;

import com.t08.monitor.contract.MetricType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** 지표 상태 저장소(judge). */
public interface MetricStatusRepository extends JpaRepository<MetricStatus, MetricStatusId> {
    List<MetricStatus> findByServerId(Long serverId);
    Optional<MetricStatus> findByServerIdAndMetric(Long serverId, MetricType metric);
}
