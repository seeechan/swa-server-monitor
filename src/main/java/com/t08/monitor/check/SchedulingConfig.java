package com.t08.monitor.check;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * 검사 스케줄러 스레드 풀. poolSize 8 = 동시 실행 상한(확정 결정, 계획서 2장).
 * 서버마다 고정 주기 작업을 걸어 서버 간 독립 실행(Introduce concurrency), 같은 서버는 순차 실행을 얻는다.
 */
@Configuration
public class SchedulingConfig {

    @Bean(destroyMethod = "shutdown")
    public TaskScheduler checkTaskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(8);
        scheduler.setThreadNamePrefix("check-");
        scheduler.setRemoveOnCancelPolicy(true);
        scheduler.initialize();
        return scheduler;
    }
}
