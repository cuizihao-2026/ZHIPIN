package com.zhipin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private Deepseek deepseek = new Deepseek();
    private Agent agent = new Agent();

    public Deepseek getDeepseek() { return deepseek; }
    public void setDeepseek(Deepseek deepseek) { this.deepseek = deepseek; }

    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }

    // 兼容旧的直接访问方式
    public String getApiKey() { return deepseek.getApiKey(); }
    public String getBaseUrl() { return deepseek.getBaseUrl(); }
    public String getModel() { return deepseek.getModel(); }

    public static class Deepseek {
        private String apiKey;
        private String baseUrl;
        private String model;

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
    }

    public static class Agent {
        private String url = "http://localhost:5000";

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }
}
