# 파티션별 소스 변경 비교: `ext-rule` → `ext-agent`

생성: `scripts/diff-by-partition ext-rule ext-agent` · 대상: `src/main` 아래 `.java` (테스트 제외)

## 파티션별 변경 파일 수

| 파티션 | 추가 | 수정 | 삭제 |
|---|---:|---:|---:|
| contract | 0 | 3 | 0 |
| target | 0 | 1 | 0 |
| check | 1 | 4 | 0 |
| ui | 0 | 2 | 0 |

> judge(상태 판정)와 incident(장애 이력)의 수정·추가가 0이면 QAS-03/03b의 "판정·이력 수정 0곳"이 증명된다.
> judge/rule 은 복합 규칙 증거를 위해 judge와 분리해 셌다(rule 행).

## 추가된 파일

- `com/t08/monitor/check/RemoteAgentMetricsCollector.java`

## 수정된 파일

- `com/t08/monitor/check/CheckController.java`
- `com/t08/monitor/check/LocalOsMetricsCollector.java`
- `com/t08/monitor/check/NotCollectingCollector.java`
- `com/t08/monitor/check/ResourceMetricsCollector.java`
- `com/t08/monitor/contract/CollectMode.java`
- `com/t08/monitor/contract/CollectSpec.java`
- `com/t08/monitor/contract/ServerOptions.java`
- `com/t08/monitor/target/Server.java`
- `com/t08/monitor/ui/ApiController.java`
- `com/t08/monitor/ui/ServerForm.java`

## 삭제된 파일

- (없음)

## 파일 단위 diff

```diff
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/check/CheckController.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/check/CheckController.java	2026-12-08 10:25:34
@@ -58,7 +58,7 @@
 
         ResourceMetricsCollector collector = collectors.getOrDefault(
                 snap.collectSpec().mode(), collectors.get(CollectMode.NONE));
-        Readings readings = collector.collect(snap.collectSpec().diskPath()); // A-4 (Polymorphism)
+        Readings readings = collector.collect(snap.collectSpec()); // A-4 (Polymorphism)
 
         CheckResult cr = new CheckResult(serverId, http, readings, Instant.now()); // A-5
 
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/check/LocalOsMetricsCollector.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/check/LocalOsMetricsCollector.java	2026-12-08 10:25:34
@@ -2,6 +2,7 @@
 
 import com.sun.management.OperatingSystemMXBean;
 import com.t08.monitor.contract.CollectMode;
+import com.t08.monitor.contract.CollectSpec;
 import com.t08.monitor.contract.MetricType;
 import com.t08.monitor.contract.Reading;
 import com.t08.monitor.contract.Readings;
@@ -28,8 +29,8 @@
     }
 
     @Override
-    public Readings collect(String diskPath) {
-        return Readings.of(readCpu(), readMemory(), readDisk(diskPath));
+    public Readings collect(CollectSpec spec) {
+        return Readings.of(readCpu(), readMemory(), readDisk(spec.diskPath()));
     }
 
     private Reading readCpu() {
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/check/NotCollectingCollector.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/check/NotCollectingCollector.java	2026-12-08 10:25:34
@@ -1,6 +1,7 @@
 package com.t08.monitor.check;
 
 import com.t08.monitor.contract.CollectMode;
+import com.t08.monitor.contract.CollectSpec;
 import com.t08.monitor.contract.Readings;
 import org.springframework.stereotype.Component;
 
@@ -17,7 +18,7 @@
     }
 
     @Override
-    public Readings collect(String diskPath) {
+    public Readings collect(CollectSpec spec) {
         return Readings.notCollected();
     }
 }
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/check/ResourceMetricsCollector.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/check/ResourceMetricsCollector.java	2026-12-08 10:25:34
@@ -1,15 +1,17 @@
 package com.t08.monitor.check;
 
 import com.t08.monitor.contract.CollectMode;
+import com.t08.monitor.contract.CollectSpec;
 import com.t08.monitor.contract.Readings;
 
 /**
  * 자원 수집 인터페이스(확장점, D6, QAS-03b). 수집 방식마다 같은 형식(Readings)으로 지표별 수집 결과를 반환한다.
- * 각 구현은 자신이 담당하는 CollectMode를 알려주고, CheckController가 회차 설정의 mode로 구현을 고른다.
+ * 회차 설정(CollectSpec)을 통째로 받아, 로컬은 디스크 경로를, 원격 에이전트는 접속 설정을 읽는다.
+ * (확장 2에서 collect가 CollectSpec을 받도록 바뀌었지만 이는 검사·수집 파티션 내부 변경이고 판정·이력은 그대로다.)
  */
 public interface ResourceMetricsCollector {
 
     CollectMode mode();
 
-    Readings collect(String diskPath);
+    Readings collect(CollectSpec spec);
 }
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/contract/CollectMode.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/contract/CollectMode.java	2026-12-08 10:25:34
@@ -5,6 +5,7 @@
  * judge 파티션은 이 열거형을 참조하지 않는다(QAS-03b, 계획서 3.5·ArchUnit).
  */
 public enum CollectMode {
-    LOCAL, // 로컬 수집
-    NONE   // 수집 안 함
+    LOCAL,        // 로컬 수집
+    NONE,         // 수집 안 함
+    REMOTE_AGENT  // 원격 경량 에이전트(Pull) — 확장 2(QAS-03b). 값 형식 확장일 뿐 판정은 모른다.
 }
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/contract/CollectSpec.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/contract/CollectSpec.java	2026-12-08 10:25:34
@@ -1,15 +1,25 @@
 package com.t08.monitor.contract;
 
 /**
- * 자원 수집 설정(수집 방식, 디스크 경로). 확장 시 에이전트 접속 설정이 여기에만 추가된다(계획서 3.5).
- * judge 파티션은 이 타입을 참조하지 않는다(QAS-03b, ArchUnit).
+ * 자원 수집 설정. 확장 2에서 에이전트 접속 설정(agentUrl·agentToken·agentTimeoutMs)이 여기에만 추가됐다(계획서 6.3, 값 형식 확장).
+ * judge 파티션은 이 타입을 참조하지 않는다(QAS-03b, ArchUnit) — 그래서 필드가 늘어도 판정은 바뀌지 않는다.
  */
-public record CollectSpec(CollectMode mode, String diskPath) {
+public record CollectSpec(
+        CollectMode mode,
+        String diskPath,
+        String agentUrl,
+        String agentToken,
+        Integer agentTimeoutMs) {
+
     public static CollectSpec local(String diskPath) {
-        return new CollectSpec(CollectMode.LOCAL, diskPath);
+        return new CollectSpec(CollectMode.LOCAL, diskPath, null, null, null);
     }
 
     public static CollectSpec none(String diskPath) {
-        return new CollectSpec(CollectMode.NONE, diskPath);
+        return new CollectSpec(CollectMode.NONE, diskPath, null, null, null);
     }
+
+    public static CollectSpec remote(String diskPath, String agentUrl, String agentToken, int agentTimeoutMs) {
+        return new CollectSpec(CollectMode.REMOTE_AGENT, diskPath, agentUrl, agentToken, agentTimeoutMs);
+    }
 }
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/contract/ServerOptions.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/contract/ServerOptions.java	2026-12-08 10:25:34
@@ -4,7 +4,7 @@
 
 /**
  * 운영자가 제출한 설정 묶음(External Event 2·3의 options/changes). 미지정 값은 null로 두고 Server가 기본값을 적용한다.
- * thresholds는 지표별 임계값(CPU·MEMORY·DISK·RESPONSE_TIME) 중 제출한 것만 담는다.
+ * 확장 2에서 에이전트 접속 설정 3개가 추가됐다(계획서 6.3, 등록 항목 변경).
  */
 public record ServerOptions(
         Integer periodMs,
@@ -13,12 +13,22 @@
         Integer recoverThreshold,
         CollectMode collectMode,
         String diskPath,
-        Map<MetricType, Double> thresholds) {
+        Map<MetricType, Double> thresholds,
+        String agentUrl,
+        String agentToken,
+        Integer agentTimeoutMs) {
 
     public ServerOptions {
         thresholds = thresholds == null ? Map.of() : Map.copyOf(thresholds);
     }
 
+    /** 기존 7-인자 호환(에이전트 설정 없음). */
+    public ServerOptions(Integer periodMs, Integer httpTimeoutMs, Integer failThreshold, Integer recoverThreshold,
+                         CollectMode collectMode, String diskPath, Map<MetricType, Double> thresholds) {
+        this(periodMs, httpTimeoutMs, failThreshold, recoverThreshold, collectMode, diskPath, thresholds,
+                null, null, null);
+    }
+
     /** 아무 설정도 지정하지 않음(모두 기본값). */
     public static ServerOptions empty() {
         return new ServerOptions(null, null, null, null, null, null, Map.of());
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/target/Server.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/target/Server.java	2026-12-08 10:25:34
@@ -49,6 +49,16 @@
     @Column(name = "disk_path", nullable = false, length = 300)
     private String diskPath;
 
+    // 확장 2: 원격 에이전트 접속 설정(계획서 6.3). REMOTE_AGENT일 때만 쓴다.
+    @Column(name = "agent_url", length = 500)
+    private String agentUrl;
+
+    @Column(name = "agent_token", length = 300)
+    private String agentToken;
+
+    @Column(name = "agent_timeout_ms")
+    private Integer agentTimeoutMs;
+
     @Version
     @Column(nullable = false)
     private long version;
@@ -98,7 +108,14 @@
             if (o.recoverThreshold() != null) this.recoverThreshold = o.recoverThreshold();
             if (o.collectMode() != null) this.collectMode = o.collectMode();
             if (o.diskPath() != null && !o.diskPath().isBlank()) this.diskPath = o.diskPath().trim();
+            if (o.agentUrl() != null) this.agentUrl = o.agentUrl().isBlank() ? null : o.agentUrl().trim();
+            if (o.agentToken() != null) this.agentToken = o.agentToken().isBlank() ? null : o.agentToken();
+            if (o.agentTimeoutMs() != null) this.agentTimeoutMs = o.agentTimeoutMs();
         }
+        // REMOTE_AGENT이고 제한시간 미지정이면 기본 2초(계획서 6.3)
+        if (this.collectMode == CollectMode.REMOTE_AGENT && this.agentTimeoutMs == null) {
+            this.agentTimeoutMs = 2_000;
+        }
         syncCriteria(creating, o == null ? Map.of() : o.thresholds());
         validate();
     }
@@ -128,6 +145,15 @@
         if (httpTimeoutMs >= periodMs) errors.add("HTTP 제한시간은 검사 주기보다 짧아야 합니다.");
         if (failThreshold < 1) errors.add("장애 확정 횟수는 1 이상이어야 합니다.");
         if (recoverThreshold < 1) errors.add("복구 횟수는 1 이상이어야 합니다.");
+        if (collectMode == CollectMode.REMOTE_AGENT) {
+            // 확장 2 검증(계획서 6.3): 에이전트 URL 필수, 제한시간 > 0, HTTP 제한시간 + 에이전트 제한시간 < 검사 주기.
+            if (agentUrl == null || agentUrl.isBlank()) errors.add("원격 에이전트 URL은 필수입니다.");
+            if (agentTimeoutMs == null || agentTimeoutMs <= 0) {
+                errors.add("에이전트 제한시간은 양수여야 합니다.");
+            } else if (httpTimeoutMs + agentTimeoutMs >= periodMs) {
+                errors.add("HTTP 제한시간 + 에이전트 제한시간은 검사 주기보다 짧아야 합니다.");
+            }
+        }
         for (AlertCriterion c : criteria) {
             if (c.metric() == MetricType.RESPONSE_TIME) {
                 if (c.threshold() <= 0) errors.add("응답 시간 주의 임계값은 양수여야 합니다.");
@@ -148,7 +174,7 @@
         }
         long sid = id == null ? 0L : id; // 미영속 서버(단위 시험)에서도 스냅샷을 만들 수 있게 한다
         return new CheckSnapshot(sid, url, periodMs, httpTimeoutMs, failThreshold, recoverThreshold,
-                thresholds, new CollectSpec(collectMode, diskPath));
+                thresholds, new CollectSpec(collectMode, diskPath, agentUrl, agentToken, agentTimeoutMs));
     }
 
     /** 삭제 = 비활성 전환(E-1.1, DC-09). 실제로 지우지 않는다. */
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/ui/ApiController.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/ui/ApiController.java	2026-12-08 10:25:34
@@ -50,7 +50,8 @@
             Integer periodMs, Integer httpTimeoutMs,
             Integer failThreshold, Integer recoverThreshold,
             CollectMode collectMode, String diskPath,
-            Double cpuThreshold, Double memoryThreshold, Double diskThreshold, Double responseTimeThreshold) {
+            Double cpuThreshold, Double memoryThreshold, Double diskThreshold, Double responseTimeThreshold,
+            String agentUrl, String agentToken, Integer agentTimeoutMs) {
 
         ServerOptions toOptions() {
             Map<MetricType, Double> thresholds = new EnumMap<>(MetricType.class);
@@ -59,7 +60,7 @@
             if (diskThreshold != null) thresholds.put(MetricType.DISK, diskThreshold);
             if (responseTimeThreshold != null) thresholds.put(MetricType.RESPONSE_TIME, responseTimeThreshold);
             return new ServerOptions(periodMs, httpTimeoutMs, failThreshold, recoverThreshold,
-                    collectMode, diskPath, thresholds);
+                    collectMode, diskPath, thresholds, agentUrl, agentToken, agentTimeoutMs);
         }
     }
 
--- /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/ui/ServerForm.java	2026-12-08 10:17:58
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/ui/ServerForm.java	2026-12-08 10:25:34
@@ -25,6 +25,9 @@
     private Double responseTimeThreshold;
     private CollectMode collectMode;
     private String diskPath;
+    private String agentUrl;
+    private String agentToken;
+    private Integer agentTimeoutMs;
 
     public ServerOptions toOptions() {
         Map<MetricType, Double> thresholds = new EnumMap<>(MetricType.class);
@@ -33,7 +36,8 @@
         if (diskThreshold != null) thresholds.put(MetricType.DISK, diskThreshold);
         if (responseTimeThreshold != null) thresholds.put(MetricType.RESPONSE_TIME, responseTimeThreshold);
         return new ServerOptions(periodMs, httpTimeoutMs, failThreshold, recoverThreshold,
-                collectMode, blankToNull(diskPath), thresholds);
+                collectMode, blankToNull(diskPath), thresholds,
+                blankToNull(agentUrl), blankToNull(agentToken), agentTimeoutMs);
     }
 
     private static String blankToNull(String s) {
@@ -64,4 +68,10 @@
     public void setCollectMode(CollectMode collectMode) { this.collectMode = collectMode; }
     public String getDiskPath() { return diskPath; }
     public void setDiskPath(String diskPath) { this.diskPath = diskPath; }
+    public String getAgentUrl() { return agentUrl; }
+    public void setAgentUrl(String agentUrl) { this.agentUrl = agentUrl; }
+    public String getAgentToken() { return agentToken; }
+    public void setAgentToken(String agentToken) { this.agentToken = agentToken; }
+    public Integer getAgentTimeoutMs() { return agentTimeoutMs; }
+    public void setAgentTimeoutMs(Integer agentTimeoutMs) { this.agentTimeoutMs = agentTimeoutMs; }
 }
--- /dev/null	2026-12-08 10:25:34
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-agent/java/com/t08/monitor/check/RemoteAgentMetricsCollector.java	2026-12-08 10:25:34
@@ -0,0 +1,97 @@
+package com.t08.monitor.check;
+
+import com.fasterxml.jackson.databind.JsonNode;
+import com.fasterxml.jackson.databind.ObjectMapper;
+import com.t08.monitor.contract.*;
+import org.springframework.stereotype.Component;
+
+import java.net.URI;
+import java.net.URLEncoder;
+import java.net.http.HttpClient;
+import java.net.http.HttpRequest;
+import java.net.http.HttpResponse;
+import java.nio.charset.StandardCharsets;
+import java.time.Duration;
+
+/**
+ * 확장 2 — 원격 경량 에이전트 수집기(계획서 6.3, QAS-03b). 에이전트에 Pull로 자원 지표를 물어본다.
+ * GET {agentUrl}/metrics?disk={diskPath}, 헤더 X-Agent-Token. 제한시간 agentTimeoutMs(Bound execution times).
+ * 시간 초과·연결 실패·401·형식 오류면 3개 지표 모두 FAILED(사유 기록) — HTTP 판정에는 영향을 주지 않는다.
+ *
+ * 수집기 하나를 추가할 뿐 판정·이력 로직은 바뀌지 않는다(QAS-03b). 같은 형식(Readings)을 반환한다.
+ */
+@Component
+public class RemoteAgentMetricsCollector implements ResourceMetricsCollector {
+
+    private final HttpClient client = HttpClient.newBuilder()
+            .connectTimeout(Duration.ofSeconds(5))
+            .build();
+    private final ObjectMapper mapper;
+
+    public RemoteAgentMetricsCollector(ObjectMapper mapper) {
+        this.mapper = mapper;
+    }
+
+    @Override
+    public CollectMode mode() {
+        return CollectMode.REMOTE_AGENT;
+    }
+
+    @Override
+    public Readings collect(CollectSpec spec) {
+        int timeout = spec.agentTimeoutMs() != null ? spec.agentTimeoutMs() : 2_000;
+        try {
+            String uri = spec.agentUrl() + "/metrics?disk="
+                    + URLEncoder.encode(spec.diskPath(), StandardCharsets.UTF_8);
+            HttpRequest request = HttpRequest.newBuilder()
+                    .uri(URI.create(uri))
+                    .timeout(Duration.ofMillis(timeout))
+                    .header("X-Agent-Token", spec.agentToken() == null ? "" : spec.agentToken())
+                    .GET()
+                    .build();
+            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
+            if (response.statusCode() == 401) {
+                return allFailed("에이전트 인증 실패(401)");
+            }
+            if (response.statusCode() != 200) {
+                return allFailed("에이전트 오류 응답: " + response.statusCode());
+            }
+            JsonNode root = mapper.readTree(response.body());
+            return Readings.of(
+                    parse(root.get("cpu"), MetricType.CPU),
+                    parse(root.get("memory"), MetricType.MEMORY),
+                    parse(root.get("disk"), MetricType.DISK));
+        } catch (java.net.http.HttpTimeoutException e) {
+            return allFailed("에이전트 시간 초과");
+        } catch (Exception e) {
+            return allFailed("에이전트 수집 실패: " + e.getClass().getSimpleName());
+        }
+    }
+
+    private Reading parse(JsonNode node, MetricType metric) {
+        if (node == null || node.isMissingNode() || node.isNull()) {
+            return Reading.failed(metric, "에이전트 응답에 " + metric + " 없음");
+        }
+        String result = node.path("result").asText("");
+        switch (result) {
+            case "MEASURED":
+                if (node.hasNonNull("value")) {
+                    return Reading.measured(metric, node.get("value").asDouble());
+                }
+                return Reading.failed(metric, "측정값 없음");
+            case "FAILED":
+                return Reading.failed(metric, node.path("reason").asText("수집 실패"));
+            case "NOT_COLLECTED":
+                return Reading.notCollected(metric);
+            default:
+                return Reading.failed(metric, "알 수 없는 수집 결과: " + result);
+        }
+    }
+
+    private Readings allFailed(String reason) {
+        return Readings.of(
+                Reading.failed(MetricType.CPU, reason),
+                Reading.failed(MetricType.MEMORY, reason),
+                Reading.failed(MetricType.DISK, reason));
+    }
+}
```
