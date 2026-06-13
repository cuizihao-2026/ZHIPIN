package com.zhipin.service.impl;

import com.zhipin.config.SmsProperties;
import com.zhipin.service.SmsService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 内存版短信验证码服务（开发/演示用）
 * 验证码打印到控制台，不走真实短信通道
 */
@Service
@ConditionalOnProperty(name = "sms.provider", havingValue = "memory", matchIfMissing = true)
public class MemorySmsServiceImpl implements SmsService {

    private static final long EXPIRE_MINUTES = 5L;
    private static final long SEND_INTERVAL_SECONDS = 60L;
    private static final int DAILY_MAX_COUNT = 10;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ConcurrentHashMap<String, CodeEntry> codeMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Deque<Long>> dailyCounter = new ConcurrentHashMap<>();
    private final SmsProperties smsProperties;

    public MemorySmsServiceImpl(SmsProperties smsProperties) {
        this.smsProperties = smsProperties;

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sms-code-cleaner");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::cleanup, 5, 5, TimeUnit.MINUTES);
    }

    @Override
    public String sendCode(String phone, String purpose) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new RuntimeException("手机号格式不正确");
        }
        if (purpose == null || purpose.isEmpty()) {
            throw new RuntimeException("验证码用途不能为空");
        }

        String key = phone + ":" + purpose;
        long now = System.currentTimeMillis();

        CodeEntry exist = codeMap.get(key);
        if (exist != null && (now - exist.lastSendAt) < SEND_INTERVAL_SECONDS * 1000L) {
            long wait = SEND_INTERVAL_SECONDS - (now - exist.lastSendAt) / 1000L;
            throw new RuntimeException("发送过于频繁，请 " + wait + " 秒后再试");
        }

        Deque<Long> deque = dailyCounter.computeIfAbsent(phone, k -> new ArrayDeque<>());
        synchronized (deque) {
            long oneDayAgo = now - TimeUnit.DAYS.toMillis(1);
            while (!deque.isEmpty() && deque.peekFirst() < oneDayAgo) {
                deque.pollFirst();
            }
            if (deque.size() >= DAILY_MAX_COUNT) {
                throw new RuntimeException("今日发送次数已达上限");
            }
            deque.addLast(now);
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        long expireAt = now + TimeUnit.MINUTES.toMillis(EXPIRE_MINUTES);
        codeMap.put(key, new CodeEntry(code, now, expireAt));

        System.out.println("[SMS-内存模式] 手机号=" + phone
                + "，用途=" + purpose
                + "，验证码=" + code
                + "（签名：" + smsProperties.getSignName() + "）"
                + " 5分钟内有效");

        return code;
    }

    @Override
    public boolean verifyCode(String phone, String purpose, String code) {
        if (phone == null || purpose == null || code == null) {
            return false;
        }
        String key = phone + ":" + purpose;
        CodeEntry entry = codeMap.get(key);
        if (entry == null) {
            return false;
        }
        if (System.currentTimeMillis() > entry.expireAt) {
            codeMap.remove(key);
            return false;
        }
        if (entry.code.equals(code)) {
            codeMap.remove(key);
            return true;
        }
        return false;
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        codeMap.entrySet().removeIf(e -> e.getValue().expireAt < now);
    }

    private static class CodeEntry {
        final String code;
        final long lastSendAt;
        final long expireAt;

        CodeEntry(String code, long lastSendAt, long expireAt) {
            this.code = code;
            this.lastSendAt = lastSendAt;
            this.expireAt = expireAt;
        }
    }
}
