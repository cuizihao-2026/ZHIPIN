package com.zhipin.util;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 基于滑动窗口的简单限流器
 * 用于防止短信轰炸、暴力破解等攻击
 */
public class RateLimiter {

    private static final ConcurrentHashMap<String, RequestRecord> records = new ConcurrentHashMap<>();

    /**
     * 检查是否允许请求
     * @param key 限流键（如 IP + 接口路径，或手机号）
     * @param maxRequests 窗口期内最大请求数
     * @param windowSeconds 窗口期（秒）
     * @return true 允许请求，false 被限流
     */
    public static boolean isAllowed(String key, int maxRequests, int windowSeconds) {
        long now = System.currentTimeMillis();
        long windowStart = now - (windowSeconds * 1000L);

        RequestRecord record = records.compute(key, (k, v) -> {
            if (v == null || v.windowStart < windowStart) {
                return new RequestRecord(now, 1);
            }
            v.count.incrementAndGet();
            return v;
        });

        return record.count.get() <= maxRequests;
    }

    /**
     * 获取剩余等待时间（秒）
     */
    public static int getRemainingSeconds(String key, int windowSeconds) {
        RequestRecord record = records.get(key);
        if (record == null) return 0;
        long elapsed = (System.currentTimeMillis() - record.windowStart) / 1000;
        int remaining = windowSeconds - (int) elapsed;
        return Math.max(0, remaining);
    }

    private static class RequestRecord {
        final long windowStart;
        final AtomicInteger count;

        RequestRecord(long windowStart, int count) {
            this.windowStart = windowStart;
            this.count = new AtomicInteger(count);
        }
    }
}
