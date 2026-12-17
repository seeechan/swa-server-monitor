package com.t08.monitor.target;

import com.t08.monitor.contract.CheckSnapshot;
import com.t08.monitor.contract.ServerSummary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 대상·설정의 읽기·잠금 연산(계획서 3.3). ServerRegistry에서 떼어내 순환 의존(DIP)을 끊는다.
 * 저장소에만 의존하므로 judge(경로 ①)·check(A-1·A-2)·query(④)가 이 빈을 통해 대상·설정을 읽는다.
 */
@Component
public class ServerLookup {

    private final ServerRepository servers;

    public ServerLookup(ServerRepository servers) {
        this.servers = servers;
    }

    /** 활성 서버인지(A-1). 비활성이면 검사를 시작하지 않는다(UC1 2a). */
    @Transactional(readOnly = true)
    public boolean isActive(long serverId) {
        return servers.findByIdAndActiveTrue(serverId).isPresent();
    }

    /**
     * 서버 행을 비관적 잠금으로 잡고 활성 여부를 돌려준다(경로 ①, 판정 회차 트랜잭션 안).
     * 삭제·판정 경합을 같은 서버 행 잠금으로 직렬화한다(확정 결정, TEST-06). 호출자 트랜잭션을 요구한다.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean lockAndCheckActive(long serverId) {
        return servers.findByIdForUpdate(serverId)
                .map(Server::isActive)
                .orElse(false);
    }

    /** 회차 시작 때 설정·판정 기준을 한 번 읽어 고정한다(A-2, D7). 비활성이면 비어 있음. */
    @Transactional(readOnly = true)
    public Optional<CheckSnapshot> snapshot(long serverId) {
        return servers.findByIdAndActiveTrue(serverId).map(Server::snapshot);
    }

    @Transactional(readOnly = true)
    public Optional<ServerSummary> find(long serverId) {
        return servers.findById(serverId).map(Server::toSummary);
    }

    @Transactional(readOnly = true)
    public List<ServerSummary> listServers() {
        return servers.findAllByOrderByIdAsc().stream().map(Server::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<Long> activeServerIds() {
        return servers.findByActiveTrue().stream().map(Server::id).toList();
    }
}
