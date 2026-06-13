package com.zhipin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "sms")
public class SmsProperties {

    /**
     * 短信服务提供商：memory（内存，开发用）/ aliyun（阿里云短信，真实发送）
     */
    private String provider = "memory";

    /**
     * 短信签名（需在阿里云号码认证服务后台审核通过）
     */
    private String signName = "智聘";

    /**
     * 短信模板 CODE（需在阿里云号码认证服务后台审核通过）
     * 模板需包含变量：${code}（验证码）、${min}（有效分钟数）
     */
    private String templateCode = "100001";

    /**
     * 重置密码专用模板 CODE
     */
    private String resetTemplateCode = "100003";

    /**
     * RAM 子账号 AccessKey ID
     */
    private String accessKeyId;

    /**
     * RAM 子账号 AccessKey Secret
     */
    private String accessKeySecret;

    /**
     * 号码认证服务 API Endpoint（固定：dypnsapi.aliyuncs.com）
     */
    private String endpoint = "dypnsapi.aliyuncs.com";

    /**
     * 区域 ID，默认 cn-hangzhou
     */
    private String region = "cn-hangzhou";

    /**
     * 验证码有效分钟数，默认 5 分钟
     */
    private long expireMinutes = 5;

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getSignName() { return signName; }
    public void setSignName(String signName) { this.signName = signName; }

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getResetTemplateCode() { return resetTemplateCode; }
    public void setResetTemplateCode(String resetTemplateCode) { this.resetTemplateCode = resetTemplateCode; }

    public String getAccessKeyId() { return accessKeyId; }
    public void setAccessKeyId(String accessKeyId) { this.accessKeyId = accessKeyId; }

    public String getAccessKeySecret() { return accessKeySecret; }
    public void setAccessKeySecret(String accessKeySecret) { this.accessKeySecret = accessKeySecret; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public long getExpireMinutes() { return expireMinutes; }
    public void setExpireMinutes(long expireMinutes) { this.expireMinutes = expireMinutes; }
}
