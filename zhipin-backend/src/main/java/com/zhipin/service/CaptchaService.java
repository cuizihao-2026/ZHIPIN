package com.zhipin.service;

import com.aliyun.captcha20230305.Client;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaRequest;
import com.aliyun.captcha20230305.models.VerifyIntelligentCaptchaResponse;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.zhipin.config.CaptchaProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

/**
 * 阿里云验证码 2.0 校验服务（滑块/拼图验证）
 * 使用官方 SDK
 */
@Service
public class CaptchaService {

    private final CaptchaProperties captchaProperties;
    private Client client;

    public CaptchaService(CaptchaProperties captchaProperties) {
        this.captchaProperties = captchaProperties;
    }

    @PostConstruct
    public void init() {
        try {
            Config config = new Config();
            config.accessKeyId = captchaProperties.getAccessKeyId();
            config.accessKeySecret = captchaProperties.getAccessKeySecret();
            config.endpoint = "captcha.cn-shanghai.aliyuncs.com";
            config.connectTimeout = 10000;
            config.readTimeout = 15000;
            this.client = new Client(config);
        } catch (Exception e) {
            System.err.println("[Captcha] 初始化阿里云验证码客户端失败: " + e.getMessage());
        }
    }

    public boolean verify(String captchaVerifyParam) {
        if (captchaVerifyParam == null || captchaVerifyParam.isBlank()) {
            return false;
        }
        if (client == null) {
            System.err.println("[Captcha] 客户端未初始化，请检查配置");
            return false;
        }

        try {
            VerifyIntelligentCaptchaRequest request = new VerifyIntelligentCaptchaRequest();
            request.captchaVerifyParam = captchaVerifyParam;
            request.sceneId = captchaProperties.getSceneId();

            VerifyIntelligentCaptchaResponse resp = client.verifyIntelligentCaptcha(request);

            if (resp.body != null
                    && resp.body.result != null
                    && Boolean.TRUE.equals(resp.body.result.verifyResult)) {
                return true;
            }

            String code = resp.body != null && resp.body.result != null
                    ? resp.body.result.verifyCode : "null";
            System.out.println("[Captcha] 验证失败, verifyCode=" + code);
            return false;
        } catch (TeaException error) {
            System.err.println("[Captcha] 调用阿里云验证接口异常(TeaException): " + error.getMessage());
            System.err.println("[Captcha] 错误码: " + error.getCode());
            return true;
        } catch (Exception e) {
            System.err.println("[Captcha] 调用阿里云验证接口异常: " + e.getMessage());
            return true;
        }
    }
}
