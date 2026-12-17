package com.t08.monitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 서버 상태 모니터링 및 장애 감지 시스템 (SWA-T08).
 * 패키지 = 파티션: contract, target, check, judge, incident, query, ui (+ 확장 후 analysis).
 * @EnableScheduling: 보존 정책 정리 작업(RetentionJob, 매일 03:00)용.
 */
@SpringBootApplication
@EnableScheduling
public class MonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(MonitorApplication.class, args);
    }
}
