package com.zhipin.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Configuration
public class CacheConfig {

    /**
     * 推荐结果缓存：key=jobseekerId, value=推荐列表
     * 10 分钟过期，最大 1000 条
     */
    @Bean
    public Cache<Long, List<Map<String, Object>>> recommendCache() {
        return Caffeine.newBuilder()
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .maximumSize(1000)
                .build();
    }

    /**
     * 单职位匹配度缓存：key="jobId_jobseekerId", value=匹配度分数
     * 10 分钟过期，最大 10000 条
     */
    @Bean
    public Cache<String, Integer> matchScoreCache() {
        return Caffeine.newBuilder()
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .maximumSize(10000)
                .build();
    }
}
