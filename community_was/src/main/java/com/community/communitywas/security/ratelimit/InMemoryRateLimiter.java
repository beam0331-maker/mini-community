package com.community.communitywas.security.ratelimit;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 개발 가이드 v9.0 9.2 - 로그인/회원가입 Rate Limiting.
 * "소규모 replica 1~2 수준에서는 Pod별 in-memory 카운터로 충분하며, HPA로 replica가 여러 개로 늘어나는
 * 시나리오에서만 전역 기준 판단이 정확하지 않을 수 있다"는 한계를 그대로 인지하고 채택한 MVP용 구현이다.
 * 고정 윈도(fixed window) 카운터 방식이며, 윈도가 지나면 자동으로 리셋된다.
 */
@Component
public class InMemoryRateLimiter {

    private static final class Window {
        final AtomicLong windowStartMillis;
        final AtomicLong count;

        Window(long now) {
            this.windowStartMillis = new AtomicLong(now);
            this.count = new AtomicLong(0);
        }
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    /**
     * @return 허용되면 true, 한도를 초과했으면 false
     */
    public boolean tryConsume(String key, int capacity, long windowSeconds) {
        long now = System.currentTimeMillis();
        long windowMillis = windowSeconds * 1000L;

        Window window = windows.computeIfAbsent(key, k -> new Window(now));

        synchronized (window) {
            if (now - window.windowStartMillis.get() >= windowMillis) {
                window.windowStartMillis.set(now);
                window.count.set(0);
            }
            if (window.count.get() >= capacity) {
                return false;
            }
            window.count.incrementAndGet();
            return true;
        }
    }

    public long remainingSeconds(String key, long windowSeconds) {
        Window window = windows.get(key);
        if (window == null) {
            return 0L;
        }
        long elapsedSeconds = (System.currentTimeMillis() - window.windowStartMillis.get()) / 1000L;
        long remaining = windowSeconds - elapsedSeconds;
        return Math.max(remaining, 0L);
    }
}
