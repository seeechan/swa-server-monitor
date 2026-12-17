package com.t08.monitor.ui;

import com.t08.monitor.contract.CollectMode;
import com.t08.monitor.contract.MetricType;
import com.t08.monitor.contract.ServerOptions;

import java.util.EnumMap;
import java.util.Map;

/**
 * 등록·수정 양식 바인딩 DTO(ui). 빈 값은 null로 두어 기본값/기존값을 유지한다(ServerOptions 의미).
 * ui는 이 폼을 ServerOptions로 바꿔 ServerAdminController에만 전달한다.
 */
public class ServerForm {

    private String name;
    private String url;
    private Integer periodMs;
    private Integer httpTimeoutMs;
    private Integer failThreshold;
    private Integer recoverThreshold;
    private Double cpuThreshold;
    private Double memoryThreshold;
    private Double diskThreshold;
    private Double responseTimeThreshold;
    private CollectMode collectMode;
    private String diskPath;
    private String agentUrl;
    private String agentToken;
    private Integer agentTimeoutMs;

    public ServerOptions toOptions() {
        Map<MetricType, Double> thresholds = new EnumMap<>(MetricType.class);
        if (cpuThreshold != null) thresholds.put(MetricType.CPU, cpuThreshold);
        if (memoryThreshold != null) thresholds.put(MetricType.MEMORY, memoryThreshold);
        if (diskThreshold != null) thresholds.put(MetricType.DISK, diskThreshold);
        if (responseTimeThreshold != null) thresholds.put(MetricType.RESPONSE_TIME, responseTimeThreshold);
        return new ServerOptions(periodMs, httpTimeoutMs, failThreshold, recoverThreshold,
                collectMode, blankToNull(diskPath), thresholds,
                blankToNull(agentUrl), blankToNull(agentToken), agentTimeoutMs);
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public Integer getPeriodMs() { return periodMs; }
    public void setPeriodMs(Integer periodMs) { this.periodMs = periodMs; }
    public Integer getHttpTimeoutMs() { return httpTimeoutMs; }
    public void setHttpTimeoutMs(Integer httpTimeoutMs) { this.httpTimeoutMs = httpTimeoutMs; }
    public Integer getFailThreshold() { return failThreshold; }
    public void setFailThreshold(Integer failThreshold) { this.failThreshold = failThreshold; }
    public Integer getRecoverThreshold() { return recoverThreshold; }
    public void setRecoverThreshold(Integer recoverThreshold) { this.recoverThreshold = recoverThreshold; }
    public Double getCpuThreshold() { return cpuThreshold; }
    public void setCpuThreshold(Double cpuThreshold) { this.cpuThreshold = cpuThreshold; }
    public Double getMemoryThreshold() { return memoryThreshold; }
    public void setMemoryThreshold(Double memoryThreshold) { this.memoryThreshold = memoryThreshold; }
    public Double getDiskThreshold() { return diskThreshold; }
    public void setDiskThreshold(Double diskThreshold) { this.diskThreshold = diskThreshold; }
    public Double getResponseTimeThreshold() { return responseTimeThreshold; }
    public void setResponseTimeThreshold(Double responseTimeThreshold) { this.responseTimeThreshold = responseTimeThreshold; }
    public CollectMode getCollectMode() { return collectMode; }
    public void setCollectMode(CollectMode collectMode) { this.collectMode = collectMode; }
    public String getDiskPath() { return diskPath; }
    public void setDiskPath(String diskPath) { this.diskPath = diskPath; }
    public String getAgentUrl() { return agentUrl; }
    public void setAgentUrl(String agentUrl) { this.agentUrl = agentUrl; }
    public String getAgentToken() { return agentToken; }
    public void setAgentToken(String agentToken) { this.agentToken = agentToken; }
    public Integer getAgentTimeoutMs() { return agentTimeoutMs; }
    public void setAgentTimeoutMs(Integer agentTimeoutMs) { this.agentTimeoutMs = agentTimeoutMs; }
}
