package com.t08.monitor.target;

import com.t08.monitor.contract.*;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 서버(개념 모델). 대상·설정 관리 파티션이 소유한다. 등록·수정 검증(DC-11)과 snapshot 고정(D7)을 자기가 한다.
 * 연산 근거표: «create»(C-1.2), snapshot(A-2.1), applyChanges(D-1.2), deactivate(E-1.1).
 */
@Entity
@Table(name = "server")
public class Server {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "period_ms", nullable = false)
    private int periodMs;

    @Column(name = "http_timeout_ms", nullable = false)
    private int httpTimeoutMs;

    @Column(name = "fail_threshold", nullable = false)
    private int failThreshold;

    @Column(name = "recover_threshold", nullable = false)
    private int recoverThreshold;

    @Enumerated(EnumType.STRING)
    @Column(name = "collect_mode", nullable = false, length = 20)
    private CollectMode collectMode;

    @Column(name = "disk_path", nullable = false, length = 300)
    private String diskPath;

    // 확장 2: 원격 에이전트 접속 설정(계획서 6.3). REMOTE_AGENT일 때만 쓴다.
    @Column(name = "agent_url", length = 500)
    private String agentUrl;

    @Column(name = "agent_token", length = 300)
    private String agentToken;

    @Column(name = "agent_timeout_ms")
    private Integer agentTimeoutMs;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "server", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<AlertCriterion> criteria = new ArrayList<>();

    protected Server() {}

    /** 운영자가 제출한 값으로 서버를 만든다. 미지정 값은 기본값, 주의 기준 4개를 함께 생성한다(C-1.2·1.2.1). */
    public Server(String name, String url, ServerOptions options) {
        this.name = require(name, "서버 이름");
        this.url = require(url, "HTTP 검사 URL");
        this.active = true;
        this.createdAt = Instant.now();
        applyOptions(options, true);
    }

    private static String require(String v, String label) {
        if (v == null || v.isBlank()) {
            throw new ServerValidationException(List.of(label + "은(는) 필수입니다."));
        }
        return v.trim();
    }

    /** 설정 변경(D-1.2). 제출한(비null) 값만 바꾸고 다시 검증한다. 연속 횟수는 조정하지 않는다. */
    public void applyChanges(ServerOptions changes) {
        applyOptions(changes, false);
    }

    private void applyOptions(ServerOptions o, boolean creating) {
        if (creating) {
            this.periodMs = Defaults.PERIOD_MS;
            this.httpTimeoutMs = Defaults.HTTP_TIMEOUT_MS;
            this.failThreshold = Defaults.FAIL_THRESHOLD;
            this.recoverThreshold = Defaults.RECOVER_THRESHOLD;
            this.collectMode = Defaults.COLLECT_MODE;
            this.diskPath = Defaults.DISK_PATH;
        }
        if (o != null) {
            if (o.periodMs() != null) this.periodMs = o.periodMs();
            if (o.httpTimeoutMs() != null) this.httpTimeoutMs = o.httpTimeoutMs();
            if (o.failThreshold() != null) this.failThreshold = o.failThreshold();
            if (o.recoverThreshold() != null) this.recoverThreshold = o.recoverThreshold();
            if (o.collectMode() != null) this.collectMode = o.collectMode();
            if (o.diskPath() != null && !o.diskPath().isBlank()) this.diskPath = o.diskPath().trim();
            if (o.agentUrl() != null) this.agentUrl = o.agentUrl().isBlank() ? null : o.agentUrl().trim();
            if (o.agentToken() != null) this.agentToken = o.agentToken().isBlank() ? null : o.agentToken();
            if (o.agentTimeoutMs() != null) this.agentTimeoutMs = o.agentTimeoutMs();
        }
        // REMOTE_AGENT이고 제한시간 미지정이면 기본 2초(계획서 6.3)
        if (this.collectMode == CollectMode.REMOTE_AGENT && this.agentTimeoutMs == null) {
            this.agentTimeoutMs = 2_000;
        }
        syncCriteria(creating, o == null ? Map.of() : o.thresholds());
        validate();
    }

    /** 주의 기준 4개를 유지한다. 생성 시 없는 것은 기본값, 수정 시 제출한 지표만 갱신. */
    private void syncCriteria(boolean creating, Map<MetricType, Double> submitted) {
        Map<MetricType, AlertCriterion> byMetric = new EnumMap<>(MetricType.class);
        for (AlertCriterion c : criteria) {
            byMetric.put(c.metric(), c);
        }
        for (MetricType m : MetricType.values()) {
            Double value = submitted.get(m);
            AlertCriterion existing = byMetric.get(m);
            if (existing == null) {
                double initial = value != null ? value : Defaults.thresholdDefault(m);
                criteria.add(new AlertCriterion(this, m, initial));
            } else if (value != null) {
                existing.setThreshold(value);
            }
        }
    }

    private void validate() {
        List<String> errors = new ArrayList<>();
        if (periodMs <= 0) errors.add("검사 주기는 양수여야 합니다.");
        if (httpTimeoutMs <= 0) errors.add("HTTP 제한시간은 양수여야 합니다.");
        if (httpTimeoutMs >= periodMs) errors.add("HTTP 제한시간은 검사 주기보다 짧아야 합니다.");
        if (failThreshold < 1) errors.add("장애 확정 횟수는 1 이상이어야 합니다.");
        if (recoverThreshold < 1) errors.add("복구 횟수는 1 이상이어야 합니다.");
        if (collectMode == CollectMode.REMOTE_AGENT) {
            // 확장 2 검증(계획서 6.3): 에이전트 URL 필수, 제한시간 > 0, HTTP 제한시간 + 에이전트 제한시간 < 검사 주기.
            if (agentUrl == null || agentUrl.isBlank()) errors.add("원격 에이전트 URL은 필수입니다.");
            if (agentTimeoutMs == null || agentTimeoutMs <= 0) {
                errors.add("에이전트 제한시간은 양수여야 합니다.");
            } else if (httpTimeoutMs + agentTimeoutMs >= periodMs) {
                errors.add("HTTP 제한시간 + 에이전트 제한시간은 검사 주기보다 짧아야 합니다.");
            }
        }
        for (AlertCriterion c : criteria) {
            if (c.metric() == MetricType.RESPONSE_TIME) {
                if (c.threshold() <= 0) errors.add("응답 시간 주의 임계값은 양수여야 합니다.");
            } else if (c.threshold() < 0 || c.threshold() > 100) {
                errors.add(c.metric() + " 임계값은 0~100% 범위여야 합니다.");
            }
        }
        if (!errors.isEmpty()) {
            throw new ServerValidationException(errors);
        }
    }

    /** 검사 시작 때 고정하는 설정·판정 기준(A-2.1). */
    public CheckSnapshot snapshot() {
        Map<MetricType, Double> thresholds = new EnumMap<>(MetricType.class);
        for (AlertCriterion c : criteria) {
            thresholds.put(c.metric(), c.threshold());
        }
        long sid = id == null ? 0L : id; // 미영속 서버(단위 시험)에서도 스냅샷을 만들 수 있게 한다
        return new CheckSnapshot(sid, url, periodMs, httpTimeoutMs, failThreshold, recoverThreshold,
                thresholds, new CollectSpec(collectMode, diskPath, agentUrl, agentToken, agentTimeoutMs));
    }

    /** 삭제 = 비활성 전환(E-1.1, DC-09). 실제로 지우지 않는다. */
    public void deactivate() {
        this.active = false;
    }

    public ServerSummary toSummary() {
        return new ServerSummary(id, name, url, active, collectMode, periodMs);
    }

    public Long id() { return id; }
    public String url() { return url; }
    public boolean isActive() { return active; }
    public int periodMs() { return periodMs; }
}
