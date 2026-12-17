package com.t08.monitor.judge;

import com.t08.monitor.contract.HttpResult;
import com.t08.monitor.contract.ServerState;
import com.t08.monitor.contract.Transition;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** UNIT: ServerStatus.applyHttp 전이표 전체(정책 2장, DC-01·03). 저장소 없이 시험한다. */
class ServerStatusApplyHttpTest {

    private static final int FAIL = 3;
    private static final int RECOVER = 2;
    private final Instant t = Instant.parse("2026-12-08T00:00:00Z");

    private ServerStatus status(ServerState state) {
        return new ServerStatus(1L, state);
    }

    @Test
    void 정상에서_성공이면_정상_유지_전이없음() {
        ServerStatus s = status(ServerState.NORMAL);
        Transition tr = s.applyHttp(HttpResult.SUCCESS, FAIL, RECOVER, t);
        assertThat(tr).isEqualTo(Transition.NONE);
        assertThat(s.state()).isEqualTo(ServerState.NORMAL);
        assertThat(s.httpUnavailable()).isFalse();
        assertThat(s.lastValidCheckAt()).isEqualTo(t);
    }

    @Test
    void 실패_1_2회는_주의_3회에_장애_확정() {
        ServerStatus s = status(ServerState.NORMAL);
        assertThat(s.applyHttp(HttpResult.FAILURE, FAIL, RECOVER, t)).isEqualTo(Transition.NONE);
        assertThat(s.state()).isEqualTo(ServerState.WARNING);
        assertThat(s.applyHttp(HttpResult.FAILURE, FAIL, RECOVER, t)).isEqualTo(Transition.NONE);
        assertThat(s.state()).isEqualTo(ServerState.WARNING);
        assertThat(s.applyHttp(HttpResult.FAILURE, FAIL, RECOVER, t)).isEqualTo(Transition.CONFIRMED);
        assertThat(s.state()).isEqualTo(ServerState.FAILURE);
        assertThat(s.consecutiveFailure()).isEqualTo(3);
    }

    @Test
    void 장애중_실패는_유지_연속성공_0으로() {
        ServerStatus s = status(ServerState.FAILURE);
        s.applyHttp(HttpResult.SUCCESS, FAIL, RECOVER, t); // 성공 1
        assertThat(s.consecutiveSuccess()).isEqualTo(1);
        Transition tr = s.applyHttp(HttpResult.FAILURE, FAIL, RECOVER, t);
        assertThat(tr).isEqualTo(Transition.NONE);
        assertThat(s.state()).isEqualTo(ServerState.FAILURE);
        assertThat(s.consecutiveSuccess()).isZero();
    }

    @Test
    void 장애중_연속성공_2회에_복구() {
        ServerStatus s = status(ServerState.FAILURE);
        assertThat(s.applyHttp(HttpResult.SUCCESS, FAIL, RECOVER, t)).isEqualTo(Transition.NONE);
        assertThat(s.state()).isEqualTo(ServerState.FAILURE);
        assertThat(s.applyHttp(HttpResult.SUCCESS, FAIL, RECOVER, t)).isEqualTo(Transition.RECOVERED);
        assertThat(s.state()).isEqualTo(ServerState.NORMAL);
    }

    @Test
    void 판정불가는_상태_횟수_시각_유지하고_검사불가_표시() {
        ServerStatus s = status(ServerState.WARNING);
        s.applyHttp(HttpResult.FAILURE, FAIL, RECOVER, t); // failure=1, lastValid=t
        Instant later = t.plusSeconds(10);
        Transition tr = s.applyHttp(HttpResult.UNDETERMINED, FAIL, RECOVER, later);
        assertThat(tr).isEqualTo(Transition.NONE);
        assertThat(s.state()).isEqualTo(ServerState.WARNING);
        assertThat(s.consecutiveFailure()).isEqualTo(1);     // 유지
        assertThat(s.httpUnavailable()).isTrue();
        assertThat(s.lastValidCheckAt()).isEqualTo(t);       // 유지(갱신 안 함)
    }

    @Test
    void 첫검사대기에서_첫_성공이면_정상() {
        ServerStatus s = status(ServerState.WAITING_FIRST);
        assertThat(s.applyHttp(HttpResult.SUCCESS, FAIL, RECOVER, t)).isEqualTo(Transition.NONE);
        assertThat(s.state()).isEqualTo(ServerState.NORMAL);
    }

    @Test
    void 장애확정_1회_서버는_첫_실패에서_바로_장애() {
        ServerStatus s = status(ServerState.WAITING_FIRST);
        Transition tr = s.applyHttp(HttpResult.FAILURE, 1, RECOVER, t);
        assertThat(tr).isEqualTo(Transition.CONFIRMED);
        assertThat(s.state()).isEqualTo(ServerState.FAILURE);
    }

    @Test
    void 유효결과는_검사불가_표시를_지운다() {
        ServerStatus s = status(ServerState.NORMAL);
        s.applyHttp(HttpResult.UNDETERMINED, FAIL, RECOVER, t);
        assertThat(s.httpUnavailable()).isTrue();
        s.applyHttp(HttpResult.SUCCESS, FAIL, RECOVER, t.plusSeconds(10));
        assertThat(s.httpUnavailable()).isFalse();
        assertThat(s.lastValidCheckAt()).isEqualTo(t.plusSeconds(10));
    }
}
