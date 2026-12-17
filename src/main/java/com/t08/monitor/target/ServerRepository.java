package com.t08.monitor.target;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** 대상·설정 파티션 저장소. ServerRegistry·ServerLookup만 쓴다. */
public interface ServerRepository extends JpaRepository<Server, Long> {

    Optional<Server> findByIdAndActiveTrue(Long id);

    boolean existsByUrlAndActiveTrue(String url);

    List<Server> findAllByOrderByIdAsc();

    List<Server> findByActiveTrue();

    /** 서버 행 비관적 잠금(SELECT ... FOR UPDATE). 삭제·판정 경합을 직렬화한다(확정 결정, TEST-06). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Server s where s.id = :id")
    Optional<Server> findByIdForUpdate(@Param("id") Long id);
}
