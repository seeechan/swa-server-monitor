package com.t08.monitor;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.t08.monitor.check.*;
import com.t08.monitor.contract.*;
import com.t08.monitor.incident.IncidentRepository;
import com.t08.monitor.judge.*;
import com.t08.monitor.support.IntegrationTest;
import com.t08.monitor.target.ServerRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Instant;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;

/**
 * TEST-02 (QAS-02 판정 저장 일관성). 3번째 실패 회차(CPU 95%)의 검사 결과 저장 중 오류를 주입한다.
 * 합격 기준: 부분 반영 0건(주의·연속 실패 2·CPU 정상·마지막 유효 시각 유지·이력/결과 0건), 오류 로그, 다음 회차에 장애 확정.
 */
class Test02StorageConsistencyTest extends IntegrationTest {

    @Autowired ServerRegistry registry;
    @Autowired CheckController checkController;
    @Autowired ServerStatusRepository statuses;
    @Autowired MetricStatusRepository metricStatuses;
    @Autowired IncidentRepository incidents;

    @MockitoBean CheckScheduler checkScheduler;
    @MockitoSpyBean CheckResultRepository checkResults;        // 저장 오류 주입 지점
    @MockitoSpyBean LocalOsMetricsCollector localCollector;    // CPU 값을 지정값으로 고정

    WireMockServer wm;

    @BeforeEach
    void setup() {
        wm = new WireMockServer(options().dynamicPort());
        wm.start();
        wm.stubFor(get(urlEqualTo("/")).willReturn(aResponse().withStatus(500))); // HTTP 실패
    }

    @AfterEach
    void tearDown() {
        wm.stop();
    }

    private void stubCpu(double cpu) {
        Readings r = Readings.of(
                Reading.measured(MetricType.CPU, cpu),
                Reading.measured(MetricType.MEMORY, 10),
                Reading.measured(MetricType.DISK, 10));
        Mockito.doReturn(r).when(localCollector).collect(any());
    }

    private long countResults(long id) {
        return checkResults.findByServerIdOrderByCollectedAtDesc(id, PageRequest.of(0, 100)).size();
    }

    private MetricState cpuState(long id) {
        return metricStatuses.findByServerIdAndMetric(id, MetricType.CPU).orElseThrow().state();
    }

    @Test
    void 저장_오류_회차는_부분_반영_없이_직전_값을_보존하고_다음_회차에_장애_확정() {
        long id = registry.register("s", wm.baseUrl() + "/",
                new ServerOptions(null, null, null, null, CollectMode.LOCAL, "/", Map.of())).id();

        // 실패 2회(CPU 정상)
        stubCpu(10);
        checkController.runCheck(id);
        checkController.runCheck(id);

        ServerStatus before = statuses.findByServerId(id).orElseThrow();
        Instant lastValidBefore = before.lastValidCheckAt();
        assertThat(before.state()).isEqualTo(ServerState.WARNING);
        assertThat(before.consecutiveFailure()).isEqualTo(2);
        assertThat(cpuState(id)).isEqualTo(MetricState.NORMAL);
        assertThat(countResults(id)).isEqualTo(2);

        // 3회째: CPU 95%(저장되면 장애 확정 + CPU 주의)인데 저장 중 오류 주입 → 전부 롤백
        stubCpu(95);
        Mockito.doThrow(new RuntimeException("주입된 저장 오류")).when(checkResults).save(any());
        checkController.runCheck(id); // CheckController가 JUDGE_SAVE_FAILED 로그 후 재시도 안 함
        Mockito.reset(checkResults);  // 다음 회차부터 정상 저장

        ServerStatus after = statuses.findByServerId(id).orElseThrow();
        assertThat(after.state()).isEqualTo(ServerState.WARNING);           // 주의 유지
        assertThat(after.consecutiveFailure()).isEqualTo(2);                // 연속 실패 2 유지
        assertThat(cpuState(id)).isEqualTo(MetricState.NORMAL);             // CPU 정상 유지
        assertThat(after.lastValidCheckAt()).isEqualTo(lastValidBefore);   // 마지막 유효 시각 유지
        assertThat(incidents.findByServerIdOrderByConfirmedAtDesc(id)).isEmpty(); // 이력 0건
        assertThat(countResults(id)).isEqualTo(2);                         // 이번 결과 저장 안 됨

        // 다음 회차(저장 정상, HTTP 실패): 새 검사 결과로 판정 → 연속 실패 3회째에 장애 확정
        stubCpu(10);
        checkController.runCheck(id);

        ServerStatus next = statuses.findByServerId(id).orElseThrow();
        assertThat(next.state()).isEqualTo(ServerState.FAILURE);
        assertThat(next.consecutiveFailure()).isEqualTo(3);
        assertThat(incidents.findByServerIdAndEndedAtIsNull(id)).isPresent();
        assertThat(countResults(id)).isEqualTo(3);
    }
}
