package com.ssafy.yaksok.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 기능: 로그인·가입
 * 하는 일: 비밀번호를 BCrypt로 저장·비교한다.
 */
@Configuration
public class PasswordEncoderConfig {

    /** BCrypt 비밀번호 인코더 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
