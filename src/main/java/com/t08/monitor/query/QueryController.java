package com.t08.monitor.query;

import com.t08.monitor.contract.*;
import com.t08.monitor.incident.IncidentLog;
import com.t08.monitor.judge.StatusJudge;
import com.t08.monitor.target.ServerLookup;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 조회 파티션 입구(D3·D4). 소유 데이터가 없어 각 파티션 입구에 읽기만 요청한다(허용 경로 ④).
 * 최근 검사 결과는 최신순 50건(FR-05 ③).
 */
@Component
public class QueryController {

    private static final int RECENT_LIMIT = 50;

    private final ServerLookup serverLookup;
    private final StatusJudge statusJudge;
    private final IncidentLog incidentLog;

    public QueryController(ServerLookup serverLookup, StatusJudge statusJudge, IncidentLog incidentLog) {
        this.serverLookup = serverLookup;
        this.statusJudge = statusJudge;
        this.incidentLog = incidentLog;
    }

    /** 서버 목록 + 현재 상태(F, FR-05 ①·②). */
    public List<ServerListItem> listServers() {
        List<ServerListItem> items = new ArrayList<>();
        for (ServerSummary s : serverLookup.listServers()) {
            StatusView status = statusJudge.currentStatus(s.id());
            items.add(new ServerListItem(s, status));
        }
        return items;
    }

    /** 한 서버의 상세(G, FR-05 ②~⑤). */
    public ServerDetail getServerDetail(long serverId) {
        ServerSummary server = serverLookup.find(serverId)
                .orElseThrow(() -> new IllegalArgumentException("서버 없음: " + serverId)); // G-1
        StatusView status = statusJudge.currentStatus(serverId);                             // G-2
        List<ResultView> recent = statusJudge.recentResults(serverId, RECENT_LIMIT);         // G-3
        List<IncidentView> incidents = incidentLog.history(serverId);                        // G-4
        return new ServerDetail(server, status, recent, incidents);
    }
}
