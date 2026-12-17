# 파티션별 소스 변경 비교: `base` → `ext-rule`

생성: `scripts/diff-by-partition base ext-rule` · 대상: `src/main` 아래 `.java` (테스트 제외)

## 파티션별 변경 파일 수

| 파티션 | 추가 | 수정 | 삭제 |
|---|---:|---:|---:|
| rule | 1 | 0 | 0 |

> judge(상태 판정)와 incident(장애 이력)의 수정·추가가 0이면 QAS-03/03b의 "판정·이력 수정 0곳"이 증명된다.
> judge/rule 은 복합 규칙 증거를 위해 judge와 분리해 셌다(rule 행).

## 추가된 파일

- `com/t08/monitor/judge/rule/LatencyUnderCpuPressureRule.java`

## 수정된 파일

- (없음)

## 삭제된 파일

- (없음)

## 파일 단위 diff

```diff
--- /dev/null	2026-12-08 10:18:59
+++ /Users/jeongsuhyeok/Desktop/2026-2/소아텍/SWA-T08-code/SWA-T08/.snapshots/ext-rule/java/com/t08/monitor/judge/rule/LatencyUnderCpuPressureRule.java	2026-12-08 10:17:58
@@ -0,0 +1,34 @@
+package com.t08.monitor.judge.rule;
+
+import com.t08.monitor.contract.*;
+import org.springframework.stereotype.Component;
+
+/**
+ * 확장 1 — 복합 규칙(계획서 5.2, QAS-03 증명). 기존 수집 지표(CPU·응답 시간)와 기존 임계값만 쓴다(확장점이 받는 변경).
+ * CPU 부하가 있을 때 응답 지연을 더 일찍(임계값의 절반 수준에서) 경고한다.
+ *
+ * 조건: HTTP 성공 회차이고 CPU 측정값 ≥ CPU 임계값이고 응답 시간 ≥ 응답 시간 임계값 × 0.5 → 응답 지연 = 주의.
+ * 그 밖에 CPU 측정값 있음 + HTTP 성공이면 정상, 그 외는 해당 없음(합산에서 다른 규칙 결과를 덮지 않는다).
+ *
+ * @Component로 자동 등록되므로 검사·수집·장애 이력 코드는 바뀌지 않는다(QAS-03: 수집·이력 수정 0곳).
+ */
+@Component
+public class LatencyUnderCpuPressureRule implements MetricRule {
+
+    private static final double LATENCY_FRACTION = 0.5;
+
+    @Override
+    public MetricVerdict evaluate(CheckResult cr, CheckSnapshot snap) {
+        if (cr.http().result() != HttpResult.SUCCESS) {
+            return MetricVerdict.of(MetricType.RESPONSE_TIME, MetricState.NOT_APPLICABLE);
+        }
+        Reading cpu = cr.reading(MetricType.CPU);
+        if (cpu.result() != CollectResult.MEASURED) {
+            return MetricVerdict.of(MetricType.RESPONSE_TIME, MetricState.NOT_APPLICABLE);
+        }
+        boolean cpuHigh = cpu.value() >= snap.threshold(MetricType.CPU);
+        boolean latencyHalf = cr.http().elapsedMs() >= snap.threshold(MetricType.RESPONSE_TIME) * LATENCY_FRACTION;
+        MetricState state = (cpuHigh && latencyHalf) ? MetricState.WARNING : MetricState.NORMAL;
+        return MetricVerdict.of(MetricType.RESPONSE_TIME, state);
+    }
+}
```
