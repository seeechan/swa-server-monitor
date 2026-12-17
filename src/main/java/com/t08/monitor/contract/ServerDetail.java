package com.t08.monitor.contract;

import java.util.List;

/** 한 서버의 조회 묶음(G getServerDetail). 서버 정보 + 현재 상태 + 최근 검사 결과 50건 + 장애 이력. */
public record ServerDetail(
        ServerSummary server,
        StatusView status,
        List<ResultView> recentResults,
        List<IncidentView> incidents) {

    public ServerDetail {
        recentResults = List.copyOf(recentResults);
        incidents = List.copyOf(incidents);
    }
}
