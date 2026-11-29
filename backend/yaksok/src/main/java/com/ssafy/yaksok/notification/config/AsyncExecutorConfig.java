package com.ssafy.yaksok.notification.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.support.ContextPropagatingTaskDecorator;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 기능: 복용 알림
 * 하는 일: 알림용 비동기 스레드 풀.
 * 주의: 이 풀(notificationExecutor)을 쓰는 곳이 없다 (FEATURES.md 문제 목록)
 */
@Configuration
@EnableAsync
public class AsyncExecutorConfig {

    /** 알림용 스레드 풀 (쓰는 곳 없음) */
    @Bean(name = "notificationExecutor")
    public Executor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("noti-async-");
        executor.setTaskDecorator(new ContextPropagatingTaskDecorator()); // 트레이스 문맥 전달
        executor.initialize();
        return executor;
    }
}

