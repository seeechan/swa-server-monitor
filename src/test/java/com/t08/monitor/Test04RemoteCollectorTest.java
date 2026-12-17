package com.t08.monitor;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.t08.monitor.check.CheckScheduler;
import com.t08.monitor.check.RemoteAgentMetricsCollector;
import com.t08.monitor.contract.*;
import com.t08.monitor.incident.IncidentRepository;
import com.t08.monitor.judge.MetricStatusRepository;
import com.t08.monitor.judge.ServerStatusRepository;
import com.t08.monitor.judge.StatusJudge;
import com.t08.monitor.support.IntegrationTest;
import com.t08.monitor.target.ServerLookup;
import com.t08.monitor.target.ServerRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * TEST-04 (QAS-03b 자원 수집 방식 변경 용이성). 원격 에이전트 수집기를 추가하고, 로컬 수집기와 같은 입력에서 판정이 같은지 본다.
 * 판정·이력 수정 0곳은 scripts/diff-by-partition ext-rule ext-agent 결과(docs/evidence)로 증명한다.
 * ① HTTP 성공 + CPU 95%: 정상·CPU 주의·이력 0 ② CPU 수집 실패: 정상·CPU 검사 불가·이력 0 ③ 수집 안 함 회귀.
 */
class Test04RemoteCollectorTest extends IntegrationTest {

    @Autowired ServerRegistry registry;
    @Autowired ServerLookup serverLookup;
    @Autowired StatusJudge statusJudge;
    @Autowired RemoteAgentMetricsCollector remote;
    @Autowired MetricStatusRepository metricStatuses;
    @Autowired ServerStatusRepository statuses;
    @Autowired IncidentRepository incidents;
    @MockitoBean CheckScheduler checkScheduler;

    WireMockServer agent;

    @BeforeEach
    void startAgent() {
        agent = new WireMockServer(options().dynamicPort());
        agent.start();
    }

    @AfterEach
    void stopAgent() {
        agent.stop();
    }

    private CollectSpec remoteSpec() {
        return CollectSpec.remote("/", agent.baseUrl(), "tok", 2000);
    }

    private long judgeWith(Readings readings) {
        long id = registry.register("s", "http://t04-" + System.nanoTime(), ServerOptions.empty()).id();
        CheckSnapshot snap = serverLookup.snapshot(id).orElseThrow();
        statusJudge.judge(id, new CheckResult(id, HttpOutcome.success(100), readings, Instant.now()), snap);
        return id;
    }

    private MetricState cpuState(long id) {
        return metricStatuses.findByServerIdAndMetric(id, MetricType.CPU).orElseThrow().state();
    }

    @Test
    void 사례1_CPU_95_원격수집기_결과는_로컬_동일입력과_판정이_같다() {
        agent.stubFor(get(urlPathEqualTo("/metrics"))
                .withHeader("X-Agent-Token", equalTo("tok"))
                .willReturn(okJson("{\"collectedAt\":\"2026-12-10T00:00:00Z\","
                        + "\"cpu\":{\"result\":\"MEASURED\",\"value\":95.0},"
                        + "\"memory\":{\"result\":\"MEASURED\",\"value\":60.0},"
                        + "\"disk\":{\"result\":\"MEASURED\",\"value\":30.0}}")));

        Readings remoteReadings = remote.collect(remoteSpec());
        assertThat(remoteReadings.reading(MetricType.CPU).result()).isEqualTo(CollectResult.MEASURED);
        assertThat(remoteReadings.reading(MetricType.CPU).value()).isEqualTo(95.0);

        long remoteServer = judgeWith(remoteReadings);
        // 로컬 수집기가 같은 값을 읽었을 때와 같은 형식(Readings)
        Readings localEquivalent = Readings.of(
                Reading.measured(MetricType.CPU, 95.0),
                Reading.measured(MetricType.MEMORY, 60.0),
                Reading.measured(MetricType.DISK, 30.0));
        long localServer = judgeWith(localEquivalent);

        assertThat(cpuState(remoteServer)).isEqualTo(MetricState.WARNING);        // CPU 주의
        assertThat(cpuState(localServer)).isEqualTo(cpuState(remoteServer));      // 판정 동일
        assertThat(statuses.findByServerId(remoteServer).orElseThrow().state()).isEqualTo(ServerState.NORMAL);
        assertThat(incidents.findByServerIdOrderByConfirmedAtDesc(remoteServer)).isEmpty();
    }

    @Test
    void 사례2_CPU_수집_실패는_검사_불가_서버는_정상_이력_0() {
        agent.stubFor(get(urlPathEqualTo("/metrics"))
                .willReturn(okJson("{\"collectedAt\":\"2026-12-10T00:00:00Z\","
                        + "\"cpu\":{\"result\":\"FAILED\",\"reason\":\"sampling failed\"},"
                        + "\"memory\":{\"result\":\"MEASURED\",\"value\":60.0},"
                        + "\"disk\":{\"result\":\"MEASURED\",\"value\":30.0}}")));

        Readings readings = remote.collect(remoteSpec());
        assertThat(readings.reading(MetricType.CPU).result()).isEqualTo(CollectResult.FAILED);

        long id = judgeWith(readings);
        assertThat(cpuState(id)).isEqualTo(MetricState.UNAVAILABLE);              // CPU 검사 불가
        assertThat(statuses.findByServerId(id).orElseThrow().state()).isEqualTo(ServerState.NORMAL);
        assertThat(incidents.findByServerIdOrderByConfirmedAtDesc(id)).isEmpty();
    }

    @Test
    void 사례3_수집_안_함_회귀는_해당_없음() {
        long id = judgeWith(Readings.notCollected());
        assertThat(cpuState(id)).isEqualTo(MetricState.NOT_APPLICABLE);
    }

    @Test
    void 에이전트가_응답하지_않으면_세_지표_모두_수집_실패() {
        CollectSpec spec = CollectSpec.remote("/", agent.baseUrl(), "tok", 1000); // 중지 전 URL 캡처
        agent.stop(); // 에이전트 중지 → 연결 실패
        Readings readings = remote.collect(spec);
        assertThat(readings.reading(MetricType.CPU).result()).isEqualTo(CollectResult.FAILED);
        assertThat(readings.reading(MetricType.MEMORY).result()).isEqualTo(CollectResult.FAILED);
        assertThat(readings.reading(MetricType.DISK).result()).isEqualTo(CollectResult.FAILED);
        agent = new WireMockServer(options().dynamicPort()); // @AfterEach stop 대비
        agent.start();
    }
}
