package com.t08.monitor.contract;

/**
 * 서버 목록 한 줄 + 현재 상태(FR-05 ①·②). 조회 파티션이 ServerSummary(대상·설정)와 StatusView(상태 판정)를
 * 경로 ④로 읽어 조합한다. 화면이 서버 목록에서도 상태를 보이기 위한 값(계획서 3.7).
 */
public record ServerListItem(ServerSummary server, StatusView status) {
}
