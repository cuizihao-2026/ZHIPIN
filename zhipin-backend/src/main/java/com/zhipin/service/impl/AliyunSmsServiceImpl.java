package com.zhipin.service.impl;

import com.aliyun.auth.credentials.Credential;
import com.aliyun.auth.credentials.provider.StaticCredentialProvider;
import com.aliyun.sdk.service.dypnsapi20170525.models.*;
import com.aliyun.sdk.service.dypnsapi20170525.AsyncClient;
import com.google.gson.Gson;
import darabonba.core.client.ClientOverrideConfiguration;
import com.zhipin.config.SmsProperties;
import com.zhipin.service.SmsService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Deque;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
@ConditionalOnProperty(name = "sms.provider", havingValue = "aliyun")
public class AliyunSmsServiceImpl implements SmsService {

    private static final long SEND_INTERVAL_SECONDS = 60L;
    private static final int DAILY_MAX_COUNT = 10;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Gson GSON = new Gson();

    private final SmsProperties smsProperties;
    private final AsyncClient asyncClient;
    private final long expireMinutes;

    private final ConcurrentHashMap<String, Long> lastSendAtMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Deque<Long>> dailyCounter = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CodeEntry> codeMap = new ConcurrentHashMap<>();

    public AliyunSmsServiceImpl(SmsProperties smsProperties) {
        this.smsProperties = smsProperties;
        this.expireMinutes = smsProperties.getExpireMinutes();

        if (smsProperties.getAccessKeyId() == null
                || smsProperties.getAccessKeyId().startsWith("your-")) {
            System.out.println("[SMS-警告] 阿里云 AccessKey 未配置，请修改 application.yml");
        }
        if (smsProperties.getSignName() == null || smsProperties.getTemplateCode() == null) {
            System.out.println("[SMS-警告] 短信签名或模板 CODE 未配置");
        }

        StaticCredentialProvider provider = StaticCredentialProvider.create(Credential.builder()
                .accessKeyId(smsProperties.getAccessKeyId())
                .accessKeySecret(smsProperties.getAccessKeySecret())
                .build());

        this.asyncClient = AsyncClient.builder()
                .region(smsProperties.getRegion())
                .credentialsProvider(provider)
                .overrideConfiguration(
                        ClientOverrideConfiguration.create()
                                .setEndpointOverride(smsProperties.getEndpoint())
                )
                .build();

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sms-rate-limit-cleaner");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::cleanup, 30, 30, TimeUnit.MINUTES);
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

        Long lastSendAt = lastSendAtMap.get(key);
        if (lastSendAt != null && (now - lastSendAt) < SEND_INTERVAL_SECONDS * 1000L) {
            long wait = SEND_INTERVAL_SECONDS - (now - lastSendAt) / 1000L;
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
        long expireAt = now + TimeUnit.MINUTES.toMillis(expireMinutes);

        try {
            String templateParam = GSON.toJson(Map.of(
                    "code", code,
                    "min", String.valueOf(expireMinutes)
            ));

            String templateCode = smsProperties.getTemplateCode();
            if ("reset".equals(purpose)) {
                templateCode = smsProperties.getResetTemplateCode();
            } else if ("change_phone".equals(purpose)) {
                templateCode = "100002";
            }

            SendSmsVerifyCodeRequest request = SendSmsVerifyCodeRequest.builder()
                    .phoneNumber(phone)
                    .signName(smsProperties.getSignName())
                    .templateCode(templateCode)
                    .templateParam(templateParam)
                    .build();

            CompletableFuture<SendSmsVerifyCodeResponse> future = asyncClient.sendSmsVerifyCode(request);
            SendSmsVerifyCodeResponse resp = future.get(10, TimeUnit.SECONDS);

            String bodyCode = resp.getBody() != null ? resp.getBody().getCode() : null;
            if (!"OK".equals(bodyCode)) {
                System.out.println("[SMS-失败] 阿里云返回: " + GSON.toJson(resp));
                throw new RuntimeException("短信发送失败："
                        + (resp.getBody() != null ? resp.getBody().getMessage() : bodyCode));
            }

            codeMap.put(key, new CodeEntry(code, expireAt));
            lastSendAtMap.put(key, now);

            System.out.println("[SMS-阿里云] 手机号=" + phone
                    + "，用途=" + purpose
                    + "，验证码=" + code
                    + "，RequestId=" + (resp.getBody() != null ? resp.getBody().getRequestId() : ""));

            return code;

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            System.out.println("[SMS-异常] " + e.getMessage());
            throw new RuntimeException("短信发送异常，请稍后重试");
        }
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
        long now = System.currentTimeMillis();
        if (now > entry.expireAt) {
            codeMap.remove(key);
            return false;
        }
        boolean ok = entry.code.equals(code);
        if (ok) {
            codeMap.remove(key);
        }
        return ok;
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        long oneDayAgo = now - TimeUnit.DAYS.toMillis(1);
        lastSendAtMap.entrySet().removeIf(e -> e.getValue() < oneDayAgo);
        codeMap.entrySet().removeIf(e -> e.getValue().expireAt < now);
        for (Deque<Long> deque : dailyCounter.values()) {
            synchronized (deque) {
                while (!deque.isEmpty() && deque.peekFirst() < oneDayAgo) {
                    deque.pollFirst();
                }
            }
        }
    }

    private static class CodeEntry {
        final String code;
        final long expireAt;

        CodeEntry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
