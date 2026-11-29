package com.ssafy.yaksok.global.ratelimit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 기능: 공통(요청 제한)
 * 하는 일: 사용자·계정별 토큰 버킷으로 요청을 제한한다. 서버 한 대의 메모리 안에서만 센다.
 * 연결: AnalyzeController(분석·성분표 5개/10초), AuthController(로그인 10개/30초), ProductController(제품 찾기 3개/20초)
 *
 * 사용자(또는 계정)별 요청 제한. 서버 한 대 안에서만 센다. 여러 대로 늘리면 Redis로 옮긴다.
 */
@Component
public class RateLimiter {

    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    /** 버킷에서 하나를 쓰고, 비었으면 남은 초와 함께 429를 던진다 */
    public void check(String name, Object key, int capacity, Duration refill) {
        long now = System.nanoTime();
        long waitSeconds = buckets.computeIfAbsent(name + ":" + key, k -> new TokenBucket(capacity, refill, now)).tryTake(now);
        if (waitSeconds > 0) {
            throw new TooManyRequestsException(waitSeconds);
        }
    }

    /** 1분마다 가득 찬(오래 안 쓴) 버킷을 지운다 */
    @Scheduled(fixedDelay = 60_000)
    void dropIdle() {
        long now = System.nanoTime();
        buckets.values().removeIf(b -> b.isFull(now));
    }
}
