package com.t08.monitor.judge.rule;

import com.t08.monitor.contract.MetricType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 기본 ThresholdRule 4개를 빈으로 등록한다(같은 클래스의 4 인스턴스라 명시 등록).
 * 복합 규칙 등 다른 클래스의 규칙은 @Component로 자동 등록되므로 여기를 고치지 않는다(QAS-03).
 */
@Configuration
public class RuleConfig {

    @Bean
    public MetricRule cpuThresholdRule() {
        return new ThresholdRule(MetricType.CPU);
    }

    @Bean
    public MetricRule memoryThresholdRule() {
        return new ThresholdRule(MetricType.MEMORY);
    }

    @Bean
    public MetricRule diskThresholdRule() {
        return new ThresholdRule(MetricType.DISK);
    }

    @Bean
    public MetricRule responseTimeThresholdRule() {
        return new ThresholdRule(MetricType.RESPONSE_TIME);
    }
}
