package com.t08.monitor.contract;

/** 서버 목록 한 줄 / 서버 정보(F-1 listServers, G-1 find). 대상·설정 파티션이 소유한 서버 정보. */
public record ServerSummary(
        long id,
        String name,
        String url,
        boolean active,
        CollectMode collectMode,
        int periodMs) {
}
