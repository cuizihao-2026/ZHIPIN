package com.zhipin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云验证码 2.0 配置
 */
@Configuration
@ConfigurationProperties(prefix = "captcha")
public class CaptchaProperties {

    /**
     * RAM 子账号 AccessKey ID
     */
    private String accessKeyId;

    /**
     * RAM 子账号 AccessKey Secret
     */
    private String accessKeySecret;

    /**
     * 验证码 API Endpoint
     */
    private String endpoint = "captcha.cn-shanghai.aliyuncs.com";

    /**
     * 场景 ID（在阿里云控制台 -> 验证码 2.0 -> 配置管理 中获取）
     * 建议传入，防止前端篡改场景
     */
    private String sceneId = "";

    public String getAccessKeyId() { return accessKeyId; }
    public void setAccessKeyId(String accessKeyId) { this.accessKeyId = accessKeyId; }

    public String getAccessKeySecret() { return accessKeySecret; }
    public void setAccessKeySecret(String accessKeySecret) { this.accessKeySecret = accessKeySecret; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getSceneId() { return sceneId; }
    public void setSceneId(String sceneId) { this.sceneId = sceneId; }
}
