package com.t08.monitor.judge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** 서버 상태 저장소(judge). */
public interface ServerStatusRepository extends JpaRepository<ServerStatus, Long> {
    Optional<ServerStatus> findByServerId(Long serverId);
}
