package com.t08.monitor.judge;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

/** 검사 결과 저장소(judge). 최근 50건 조회(G-3), 분석/보존용 기간 조회. */
public interface CheckResultRepository extends JpaRepository<CheckResultEntity, Long> {

    List<CheckResultEntity> findByServerIdOrderByCollectedAtDesc(Long serverId, Pageable pageable);

    List<CheckResultEntity> findByServerIdAndCollectedAtBetweenOrderByCollectedAtAsc(
            Long serverId, Instant from, Instant to);
}
