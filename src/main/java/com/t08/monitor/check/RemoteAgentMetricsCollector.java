package com.t08.monitor.check;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.t08.monitor.contract.*;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 확장 2 — 원격 경량 에이전트 수집기(계획서 6.3, QAS-03b). 에이전트에 Pull로 자원 지표를 물어본다.
 * GET {agentUrl}/metrics?disk={diskPath}, 헤더 X-Agent-Token. 제한시간 agentTimeoutMs(Bound execution times).
 * 시간 초과·연결 실패·401·형식 오류면 3개 지표 모두 FAILED(사유 기록) — HTTP 판정에는 영향을 주지 않는다.
 *
 * 수집기 하나를 추가할 뿐 판정·이력 로직은 바뀌지 않는다(QAS-03b). 같은 형식(Readings)을 반환한다.
 */
@Component
public class RemoteAgentMetricsCollector implements ResourceMetricsCollector {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper mapper;

    public RemoteAgentMetricsCollector(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public CollectMode mode() {
        return CollectMode.REMOTE_AGENT;
    }

    @Override
    public Readings collect(CollectSpec spec) {
        int timeout = spec.agentTimeoutMs() != null ? spec.agentTimeoutMs() : 2_000;
        try {
            String uri = spec.agentUrl() + "/metrics?disk="
                    + URLEncoder.encode(spec.diskPath(), StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(uri))
                    .timeout(Duration.ofMillis(timeout))
                    .header("X-Agent-Token", spec.agentToken() == null ? "" : spec.agentToken())
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401) {
                return allFailed("에이전트 인증 실패(401)");
            }
            if (response.statusCode() != 200) {
                return allFailed("에이전트 오류 응답: " + response.statusCode());
            }
            JsonNode root = mapper.readTree(response.body());
            return Readings.of(
                    parse(root.get("cpu"), MetricType.CPU),
                    parse(root.get("memory"), MetricType.MEMORY),
                    parse(root.get("disk"), MetricType.DISK));
        } catch (java.net.http.HttpTimeoutException e) {
            return allFailed("에이전트 시간 초과");
        } catch (Exception e) {
            return allFailed("에이전트 수집 실패: " + e.getClass().getSimpleName());
        }
    }

    private Reading parse(JsonNode node, MetricType metric) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return Reading.failed(metric, "에이전트 응답에 " + metric + " 없음");
        }
        String result = node.path("result").asText("");
        switch (result) {
            case "MEASURED":
                if (node.hasNonNull("value")) {
                    return Reading.measured(metric, node.get("value").asDouble());
                }
                return Reading.failed(metric, "측정값 없음");
            case "FAILED":
                return Reading.failed(metric, node.path("reason").asText("수집 실패"));
            case "NOT_COLLECTED":
                return Reading.notCollected(metric);
            default:
                return Reading.failed(metric, "알 수 없는 수집 결과: " + result);
        }
    }

    private Readings allFailed(String reason) {
        return Readings.of(
                Reading.failed(MetricType.CPU, reason),
                Reading.failed(MetricType.MEMORY, reason),
                Reading.failed(MetricType.DISK, reason));
    }
}
