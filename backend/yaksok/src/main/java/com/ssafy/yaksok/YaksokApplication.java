package com.ssafy.yaksok;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 기능: 공통(시작)
 * 하는 일: 스프링 부트 앱의 시작점. 스케줄링(알림)과 ShedLock을 켠다.
 */
@SpringBootApplication
public class YaksokApplication {

    /** 서버를 띄운다 */
    public static void main(String[] args) {
        SpringApplication.run(YaksokApplication.class, args);
    }

}
