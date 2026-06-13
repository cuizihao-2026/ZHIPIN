package com.zhipin.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 安全响应头过滤器
 * 防止 MIME 嗅探、点击劫持、XSS 等攻击
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecurityHeadersFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        // 防止浏览器 MIME 类型嗅探
        response.setHeader("X-Content-Type-Options", "nosniff");
        
        // 防止点击劫持（嵌入 iframe）
        response.setHeader("X-Frame-Options", "DENY");
        
        // XSS 过滤（旧浏览器兼容）
        response.setHeader("X-XSS-Protection", "1; mode=block");
        
        // 控制 Referer 头信息
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        
        // 权限策略：限制敏感 API 访问
        response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
        
        filterChain.doFilter(request, response);
    }
}
