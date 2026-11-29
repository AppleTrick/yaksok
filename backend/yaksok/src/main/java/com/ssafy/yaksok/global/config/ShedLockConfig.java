package com.ssafy.yaksok.global.config;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * 기능: 복용 알림
 * 하는 일: 서버가 여러 대여도 알림 스케줄러가 한 곳에서만 돌게 DB 잠금(shedlock 표)을 쓴다.
 */
@Configuration
@EnableSchedulerLock(defaultLockAtMostFor = "PT10M") // 기본 최대 락 10분
public class ShedLockConfig {

    /** DB 시각 기준 잠금 제공자 */
    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(
                JdbcTemplateLockProvider.Configuration.builder()
                        .withJdbcTemplate(new JdbcTemplate(dataSource))
                        .usingDbTime() // 서버 시간 말고 DB 시간 기준(권장)
                        .build()
        );
    }
}

