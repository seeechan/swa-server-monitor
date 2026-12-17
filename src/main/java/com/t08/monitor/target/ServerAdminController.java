package com.t08.monitor.target;

import com.t08.monitor.contract.ServerOptions;
import com.t08.monitor.contract.ServerSummary;
import org.springframework.stereotype.Component;

/**
 * 운영자의 등록·수정·삭제 요청을 받는 Controller(GRASP, D4). Spring @Controller가 아니라 서비스 빈이다(계획서 3.2).
 * 일은 ServerRegistry에 위임한다(협력 C·D·E). HTTP를 받는 @Controller는 ui 패키지에 있다.
 */
@Component
public class ServerAdminController {

    private final ServerRegistry registry;

    public ServerAdminController(ServerRegistry registry) {
        this.registry = registry;
    }

    public ServerSummary registerServer(String name, String url, ServerOptions options) {
        return registry.register(name, url, options);
    }

    public ServerSummary updateServer(long serverId, ServerOptions changes) {
        return registry.update(serverId, changes);
    }

    public void deleteServer(long serverId) {
        registry.deactivate(serverId);
    }
}
