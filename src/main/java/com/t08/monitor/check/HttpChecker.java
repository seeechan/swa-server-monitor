package com.t08.monitor.check;

import com.t08.monitor.contract.FailureCause;
import com.t08.monitor.contract.HttpOutcome;
import org.springframework.stereotype.Component;

import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

/**
 * HTTP 검사 구현(D6, High Cohesion: 요청·시간 측정·실패 원인 분류를 한 객체에 모음).
 * 리다이렉트를 따라가지 않고(Redirect.NEVER → 3xx는 실패), 요청 제한시간은 서버별 HTTP 제한시간(Bound execution times).
 * 경과 시간은 항상 기록한다(정책 1장).
 */
@Component
public class HttpChecker implements CheckItem {

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Override
    public HttpOutcome probe(String url, int timeoutMs) {
        long start = System.nanoTime();
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .GET()
                    .build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            long elapsed = elapsedMs(start);
            int code = response.statusCode();
            if (code >= 200 && code < 300) {
                return HttpOutcome.success(elapsed);
            }
            // 3xx 포함 2xx 외 응답은 실패(오류 응답, 코드 기록)
            return HttpOutcome.failure(FailureCause.ERROR_RESPONSE, elapsed, code);
        } catch (HttpTimeoutException e) {
            return HttpOutcome.failure(FailureCause.TIMEOUT, elapsedMs(start), null);
        } catch (ConnectException e) {
            return HttpOutcome.failure(FailureCause.CONNECTION, elapsedMs(start), null);
        } catch (java.io.IOException e) {
            // 연결 계열 입출력 오류는 연결 실패로 본다
            return HttpOutcome.failure(FailureCause.CONNECTION, elapsedMs(start), null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return HttpOutcome.undetermined("검사 스레드 인터럽트: " + e.getMessage(), elapsedMs(start));
        } catch (RuntimeException e) {
            // 그 밖의 내부 오류는 판정 불가(UC1 3a). 실제 시간 초과는 위에서 실패로 처리된다.
            return HttpOutcome.undetermined("내부 오류: " + e.getClass().getSimpleName(), elapsedMs(start));
        }
    }

    private static long elapsedMs(long startNano) {
        return (System.nanoTime() - startNano) / 1_000_000L;
    }
}
