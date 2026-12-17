package com.t08.monitor;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.t08.monitor.check.CheckController;
import com.t08.monitor.check.CheckScheduler;
import com.t08.monitor.contract.EndReason;
import com.t08.monitor.contract.ServerOptions;
import com.t08.monitor.incident.Incident;
import com.t08.monitor.incident.IncidentRepository;
import com.t08.monitor.support.IntegrationTest;
import com.t08.monitor.target.ServerRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * TEST-01 (QAS-01 장애 판정 신뢰성). runCheck를 직접 호출하며 WireMock 응답을 회차마다 지정한다.
 * 합격 기준: 일시 실패 이력 0건 / 3회째 1건 / 4회째 같은 ID / 첫 성공 종료 0건 / 두 번째 성공에서 복구 종료 1건.
 */
class Test01IncidentJudgementTest extends IntegrationTest {

    @Autowired ServerRegistry registry;
    @Autowired CheckController checkController;
    @Autowired IncidentRepository incidents;
    @MockitoBean CheckScheduler checkScheduler; // 배경 스케줄링 차단(수동 runCheck만 검증)

    WireMockServer wm;

    @BeforeEach
    void startWiremock() {
        wm = new WireMockServer(options().dynamicPort());
        wm.start();
    }

    @AfterEach
    void stopWiremock() {
        wm.stop();
    }

    private long register(String path) {
        return registry.register("srv-" + path, wm.baseUrl() + path, ServerOptions.empty()).id();
    }

    private void round(long serverId, String path, int httpStatus) {
        wm.stubFor(get(urlEqualTo(path)).willReturn(aResponse().withStatus(httpStatus)));
        checkController.runCheck(serverId);
    }

    @Test
    void 일시_실패는_장애_이력을_만들지_않는다() {
        long id = register("/a");
        round(id, "/a", 500); // 실패
        round(id, "/a", 500); // 실패
        round(id, "/a", 200); // 성공
        assertThat(incidents.findByServerIdOrderByConfirmedAtDesc(id)).isEmpty();
    }

    @Test
    void 지속_실패는_3회째에_확정되고_같은_ID_유지_후_두번째_성공에서_복구_종료() {
        long id = register("/b");

        round(id, "/b", 500); // 실패1 → 주의
        round(id, "/b", 500); // 실패2 → 주의
        assertThat(incidents.findByServerIdAndEndedAtIsNull(id)).isEmpty();

        round(id, "/b", 500); // 실패3 → 장애 확정
        Incident confirmed = incidents.findByServerIdAndEndedAtIsNull(id).orElseThrow();
        Long incidentId = confirmed.id();

        round(id, "/b", 500); // 실패4 → 같은 이력 유지
        Incident still = incidents.findByServerIdAndEndedAtIsNull(id).orElseThrow();
        assertThat(still.id()).isEqualTo(incidentId);

        round(id, "/b", 200); // 성공1 → 복구 대기(종료 0건)
        assertThat(incidents.findByServerIdAndEndedAtIsNull(id)).isPresent();

        round(id, "/b", 200); // 성공2 → 복구 종료
        assertThat(incidents.findByServerIdAndEndedAtIsNull(id)).isEmpty();

        List<Incident> all = incidents.findByServerIdOrderByConfirmedAtDesc(id);
        assertThat(all).hasSize(1);
        assertThat(all.get(0).id()).isEqualTo(incidentId);
        assertThat(all.get(0).endReason()).isEqualTo(EndReason.RECOVERED);
        assertThat(all.get(0).endedAt()).isNotNull();
    }
}
