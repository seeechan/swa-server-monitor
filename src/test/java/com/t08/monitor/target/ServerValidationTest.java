package com.t08.monitor.target;

import com.t08.monitor.contract.*;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UNIT: Server 입력 검증(DC-11, UC3 4a). */
class ServerValidationTest {

    private ServerOptions opts(Integer period, Integer timeout, Integer fail, Integer recover,
                               Map<MetricType, Double> thresholds) {
        return new ServerOptions(period, timeout, fail, recover, CollectMode.NONE, "/", thresholds);
    }

    @Test
    void 기본값으로_등록되고_스냅샷에_URL과_기준이_담긴다() {
        Server s = new Server("웹", "http://localhost:8080", ServerOptions.empty());
        CheckSnapshot snap = s.snapshot();
        assertThat(snap.url()).isEqualTo("http://localhost:8080");
        assertThat(snap.periodMs()).isEqualTo(Defaults.PERIOD_MS);
        assertThat(snap.httpTimeoutMs()).isEqualTo(Defaults.HTTP_TIMEOUT_MS);
        assertThat(snap.failThreshold()).isEqualTo(3);
        assertThat(snap.recoverThreshold()).isEqualTo(2);
        assertThat(snap.threshold(MetricType.CPU)).isEqualTo(90.0);
        assertThat(snap.threshold(MetricType.RESPONSE_TIME)).isEqualTo(2000.0);
    }

    @Test
    void 이름이_비면_검증_실패() {
        assertThatThrownBy(() -> new Server("  ", "http://x", ServerOptions.empty()))
                .isInstanceOf(ServerValidationException.class);
    }

    @Test
    void HTTP_제한시간이_검사주기_이상이면_실패() {
        assertThatThrownBy(() -> new Server("웹", "http://x", opts(3000, 3000, 3, 2, Map.of())))
                .isInstanceOf(ServerValidationException.class)
                .hasMessageContaining("짧아야");
    }

    @Test
    void 장애확정_횟수가_1_미만이면_실패() {
        assertThatThrownBy(() -> new Server("웹", "http://x", opts(10000, 3000, 0, 2, Map.of())))
                .isInstanceOf(ServerValidationException.class);
    }

    @Test
    void 자원_임계값이_범위를_벗어나면_실패() {
        assertThatThrownBy(() -> new Server("웹", "http://x",
                opts(10000, 3000, 3, 2, Map.of(MetricType.CPU, 150.0))))
                .isInstanceOf(ServerValidationException.class);
    }
}
