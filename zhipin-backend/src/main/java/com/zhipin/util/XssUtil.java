package com.zhipin.util;

/**
 * XSS 防护工具类
 * 对用户输入内容进行清理，防止跨站脚本攻击
 */
public class XssUtil {

    /**
     * 清理用户输入，转义 HTML 特殊字符
     */
    public static String clean(String input) {
        if (input == null) {
            return null;
        }
        
        // 转义 HTML 特殊字符
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#x27;")
            .replace("/", "&#x2F;");
    }

    /**
     * 移除所有 HTML 标签
     */
    public static String stripTags(String input) {
        if (input == null) {
            return null;
        }
        
        // 移除 HTML 标签
        return input.replaceAll("<[^>]*>", "");
    }

    /**
     * 移除危险的 HTML 属性和事件
     */
    public static String sanitize(String input) {
        if (input == null) {
            return null;
        }
        
        // 移除 script 标签
        String cleaned = input.replaceAll("(?i)<script[^>]*>.*?</script>", "");
        
        // 移除事件处理器
        cleaned = cleaned.replaceAll("(?i)\\s*on\\w+\\s*=\\s*[\"'][^\"']*[\"']", "");
        
        // 移除 javascript: 协议
        cleaned = cleaned.replaceAll("(?i)javascript\\s*:", "");
        
        // 移除 data: 协议（可能用于 XSS）
        cleaned = cleaned.replaceAll("(?i)data\\s*:", "");
        
        return cleaned;
    }
}
