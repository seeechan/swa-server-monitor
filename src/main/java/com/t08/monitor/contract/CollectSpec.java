package com.t08.monitor.contract;

/**
 * 자원 수집 설정. 확장 2에서 에이전트 접속 설정(agentUrl·agentToken·agentTimeoutMs)이 여기에만 추가됐다(계획서 6.3, 값 형식 확장).
 * judge 파티션은 이 타입을 참조하지 않는다(QAS-03b, ArchUnit) — 그래서 필드가 늘어도 판정은 바뀌지 않는다.
 */
public record CollectSpec(
        CollectMode mode,
        String diskPath,
        String agentUrl,
        String agentToken,
        Integer agentTimeoutMs) {

    public static CollectSpec local(String diskPath) {
        return new CollectSpec(CollectMode.LOCAL, diskPath, null, null, null);
    }

    public static CollectSpec none(String diskPath) {
        return new CollectSpec(CollectMode.NONE, diskPath, null, null, null);
    }

    public static CollectSpec remote(String diskPath, String agentUrl, String agentToken, int agentTimeoutMs) {
        return new CollectSpec(CollectMode.REMOTE_AGENT, diskPath, agentUrl, agentToken, agentTimeoutMs);
    }
}
