package com.t08.monitor;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.t08.monitor.check.CheckScheduler;
import com.t08.monitor.check.ScheduleRecorder;
import com.t08.monitor.contract.*;
import com.t08.monitor.judge.CheckResultEntity;
import com.t08.monitor.judge.CheckResultRepository;
import com.t08.monitor.support.IntegrationTest;
import com.t08.monitor.target.ServerRegistry;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * TEST-05 (QAS-04 동시 실행). A(5초 지연, 제한 3초 → 매회 타임아웃)와 B(정상)의 예정 시각을 같게 겹쳐 걸고 각 5회 검사한다.
 * 합격: A 대기 중 B 시작, B 누락 0회, B 시작 지연 ≤ 1초, A 타임아웃은 회차마다 HTTP 실패 1회. (실제 10초 주기, 약 1분)
 */
class Test05SchedulerConcurrencyTest extends IntegrationTest {

    @Autowired ServerRegistry registry;
    @Autowired CheckScheduler scheduler;
    @Autowired ScheduleRecorder recorder;
    @Autowired CheckResultRepository checkResults;

    WireMockServer wm;

    @BeforeEach
    void startWiremock() {
        wm = new WireMockServer(options().dynamicPort());
        wm.start();
        wm.stubFor(get(urlEqualTo("/a")).willReturn(aResponse().withStatus(200).withFixedDelay(5000))); // 5초 지연
        wm.stubFor(get(urlEqualTo("/b")).willReturn(aResponse().withStatus(200)));                      // 정상
        recorder.clear();
    }

    @AfterEach
    void tearDown() {
        wm.stop();
    }

    @Test
    void A가_타임아웃을_반복해도_B는_누락없이_제때_검사된다() {
        int period = 10_000, timeout = 3_000;
        long a = registry.register("A", wm.baseUrl() + "/a",
                new ServerOptions(period, timeout, null, null, CollectMode.NONE, "/", null)).id();
        long b = registry.register("B", wm.baseUrl() + "/b",
                new ServerOptions(period, timeout, null, null, CollectMode.NONE, "/", null)).id();

        // 예정 시각을 같은 시각으로 겹치게 둔다(순차 구조가 우연히 통과하지 못하도록).
        Instant firstExpected = Instant.now().plusMillis(1_000);
        scheduler.scheduleAt(a, period, firstExpected);
        scheduler.scheduleAt(b, period, firstExpected);

        // 각 5회가 찰 때까지 대기(약 +1,+11,+21,+31,+41초). A는 3초 타임아웃 뒤 저장되므로 A의 검사 결과 5건을 기준으로.
        Awaitility.await().atMost(Duration.ofSeconds(80)).pollInterval(Duration.ofMillis(500))
                .until(() -> checkResults.findByServerIdOrderByCollectedAtDesc(a, PageRequest.of(0, 10)).size() >= 5
                        && recorder.runCount(b) >= 5);

        scheduler.unschedule(a);
        scheduler.unschedule(b);

        // B: 누락 0회, 시작 지연 ≤ 1초(A의 대기에 막히지 않음)
        assertThat(recorder.missedCount(b)).isZero();
        List<ScheduleRecorder.Tick> bTicks = recorder.ticks(b).stream().filter(t -> !t.missed()).toList();
        assertThat(bTicks).hasSizeGreaterThanOrEqualTo(5);
        assertThat(bTicks).allSatisfy(t ->
                assertThat(t.startDelayMs()).as("B 시작 지연").isLessThanOrEqualTo(1_000));

        // A: 타임아웃 회차마다 HTTP 실패 1회
        List<CheckResultEntity> aResults = checkResults.findByServerIdOrderByCollectedAtDesc(a, PageRequest.of(0, 10));
        assertThat(aResults).hasSizeGreaterThanOrEqualTo(5);
        assertThat(aResults).allSatisfy(r -> {
            assertThat(r.httpResult()).isEqualTo(HttpResult.FAILURE);
            assertThat(r.failureCause()).isEqualTo(FailureCause.TIMEOUT);
        });
    }
}
