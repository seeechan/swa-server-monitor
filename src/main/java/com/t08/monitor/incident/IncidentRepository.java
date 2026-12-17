package com.t08.monitor.incident;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** 장애 이력 저장소(incident). */
public interface IncidentRepository extends JpaRepository<Incident, Long> {

    /** 진행 중(종료 시각 없음) 이력. 서버당 최대 1건(DC-06). */
    Optional<Incident> findByServerIdAndEndedAtIsNull(Long serverId);

    List<Incident> findByServerIdOrderByConfirmedAtDesc(Long serverId);

    List<Incident> findAllByOrderByConfirmedAtAsc();
}
