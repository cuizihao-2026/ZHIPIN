package com.zhipin.controller;

import com.zhipin.common.Result;
import com.zhipin.dto.SendSmsRequest;
import com.zhipin.dto.VerifySmsRequest;
import com.zhipin.service.CaptchaService;
import com.zhipin.service.SmsService;
import com.zhipin.util.RateLimiter;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sms")
public class SmsController {

    private final SmsService smsService;
    private final CaptchaService captchaService;

    @Value("${sms.provider:memory}")
    private String smsProvider;

    public SmsController(SmsService smsService, CaptchaService captchaService) {
        this.smsService = smsService;
        this.captchaService = captchaService;
    }

    /**
     * 发送短信验证码
     * 生产环境（aliyun provider）下，必须先通过滑块验证才能发送短信
     * 开发环境（memory provider）可跳过滑块验证
     */
    @PostMapping("/send")
    public Result<String> sendCode(@Valid @RequestBody SendSmsRequest request) {
        // 生产环境：校验滑块验证码
        if ("aliyun".equals(smsProvider)) {
            if (request.getCaptchaVerifyParam() == null || request.getCaptchaVerifyParam().isBlank()) {
                return Result.error("请先完成滑块验证");
            }
            boolean captchaOk = captchaService.verify(request.getCaptchaVerifyParam());
            if (!captchaOk) {
                return Result.error("滑块验证失败，请重新验证");
            }
        }

        // 限流：同一手机号 60 秒内只能发送 1 次
        String rateKey = "sms:" + request.getPhone();
        if (!RateLimiter.isAllowed(rateKey, 1, 60)) {
            int wait = RateLimiter.getRemainingSeconds(rateKey, 60);
            return Result.error("发送过于频繁，请 " + wait + " 秒后重试");
        }

        try {
            String code = smsService.sendCode(request.getPhone(), request.getPurpose());
            return Result.success(code);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 单独验证短信验证码（一般注册时直接传过来即可，这里保留独立校验能力）
     */
    @PostMapping("/verify")
    public Result<Boolean> verifyCode(@Valid @RequestBody VerifySmsRequest request) {
        boolean ok = smsService.verifyCode(request.getPhone(), request.getPurpose(), request.getCode());
        if (!ok) {
            return Result.error("验证码错误或已过期");
        }
        return Result.success(true);
    }

    /**
     * 纯前端校验滑块验证（用于非短信场景，如登录/注册页面前置验证）
     * 前端完成滑块后，将 captchaVerifyParam 传过来，后端校验是否通过
     */
    @PostMapping("/captcha/verify")
    public Result<Void> verifyCaptcha(@RequestBody VerifyCaptchaRequest request) {
        boolean ok = captchaService.verify(request.getCaptchaVerifyParam());
        if (!ok) {
            return Result.error("滑块验证失败");
        }
        return Result.success();
    }

    // --- 内部 DTO ---

    public static class VerifyCaptchaRequest {
        private String captchaVerifyParam;
        public String getCaptchaVerifyParam() { return captchaVerifyParam; }
        public void setCaptchaVerifyParam(String captchaVerifyParam) { this.captchaVerifyParam = captchaVerifyParam; }
    }
}
