package com.zhipin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /**
     * JWT 签名密钥（生产环境请通过环境变量 JWT_SECRET 配置）
     */
    private String secret;

    /**
     * JWT 过期时间（毫秒），默认 24 小时
     */
    private long expiration = 86400000;

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }

    public long getExpiration() { return expiration; }
    public void setExpiration(long expiration) { this.expiration = expiration; }
}
