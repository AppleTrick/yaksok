package com.ssafy.yaksok.notification.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * 기능: 복용 알림
 * 하는 일: @Scheduled 작업(알림 스케줄러, SSE 하트비트, 요청 제한 정리)을 스레드 2개로 돌린다.
 */
@Configuration
@EnableScheduling
public class SchedulerThreadPoolConfig implements SchedulingConfigurer {

    /** 스케줄러 스레드 풀(2개)을 정한다 */
    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(2);
        scheduler.setThreadNamePrefix("scheduler-");
        scheduler.initialize();
        taskRegistrar.setTaskScheduler(scheduler);
    }
}

