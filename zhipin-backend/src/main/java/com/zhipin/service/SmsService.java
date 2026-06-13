package com.zhipin.service;

public interface SmsService {
    /**
     * 发送验证码（支持内存版与阿里云号码认证服务两种实现，通过 sms.provider 切换）
     * @param phone 手机号
     * @param purpose 用途：register/login/reset/change_phone
     * @return 验证码（开发模式下可直接返回给前端日志）
     */
    String sendCode(String phone, String purpose);

    /**
     * 校验验证码，验证成功后立即失效
     * @param phone 手机号
     * @param purpose 用途
     * @param code 验证码
     * @return 是否通过
     */
    boolean verifyCode(String phone, String purpose, String code);
}
