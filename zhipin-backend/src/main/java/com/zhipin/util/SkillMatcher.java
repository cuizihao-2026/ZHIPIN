package com.zhipin.util;

import java.util.*;

/**
 * 技能匹配工具类
 * 基于 Jaccard 相似度 + 召回率综合计算求职者技能与职位要求的匹配度
 */
public class SkillMatcher {

    /**
     * 解析 JSON 数组格式的技能字符串为 Set<String>
     * 支持格式：
     *   1. JSON 数组: ["Java","Spring"]
     *   2. 逗号分隔: Java,Spring,MySQL
     *   3. 顿号/分号分隔: Java、Spring；MySQL
     */
    public static Set<String> parseSkills(String skillsStr) {
        Set<String> result = new HashSet<>();
        if (skillsStr == null || skillsStr.isBlank()) {
            return result;
        }

        String trimmed = skillsStr.trim();

        // 尝试解析为 JSON 数组
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            String inner = trimmed.substring(1, trimmed.length() - 1);
            if (!inner.isBlank()) {
                String[] parts = inner.split(",");
                for (String p : parts) {
                    String cleaned = p.trim();
                    cleaned = cleaned.replace("\"", "").replace("'", "").trim();
                    if (!cleaned.isEmpty()) {
                        result.add(normalize(cleaned));
                    }
                }
            }
            return result;
        }

        // 普通分隔符解析
        String[] parts = trimmed.split("[,，、;；\\s]+");
        for (String p : parts) {
            String s = p.trim();
            if (!s.isEmpty()) {
                result.add(normalize(s));
            }
        }
        return result;
    }

    /**
     * 规范化技能名称：去空格、统一小写、去除特殊符号
     */
    private static String normalize(String skill) {
        if (skill == null) return "";
        return skill.trim().toLowerCase().replaceAll("[\\s\\-._/]+", "");
    }

    /**
     * 计算技能匹配度（0~100）
     *
     * 综合评分公式：
     *   召回率 = 匹配项 / 职位技能总数（职位要求被满足的比例，权重 0.7）
     *   Jaccard = 匹配项 / (简历技能 ∪ 职位技能)（整体相似度，权重 0.3）
     *   综合得分 = 召回率 * 0.7 + Jaccard * 0.3
     */
    public static int calculateMatchScore(String resumeSkills, String jobSkills) {
        Set<String> resumeSet = parseSkills(resumeSkills);
        Set<String> jobSet = parseSkills(jobSkills);

        if (jobSet.isEmpty()) {
            return 0;
        }

        // 交集大小
        int intersection = 0;
        for (String s : jobSet) {
            if (containsSkill(resumeSet, s)) {
                intersection++;
            }
        }

        // 召回率：职位要求被满足的比例
        double recall = (double) intersection / jobSet.size();

        // Jaccard 相似度
        Set<String> union = new HashSet<>(resumeSet);
        union.addAll(jobSet);
        int unionSize = union.isEmpty() ? 1 : union.size();
        double jaccard = (double) intersection / unionSize;

        // 综合评分
        double score = recall * 0.7 + jaccard * 0.3;
        return (int) Math.round(score * 100);
    }

    /**
     * 检查 resumeSet 中是否包含某技能
     */
    private static boolean containsSkill(Set<String> resumeSet, String skill) {
        if (resumeSet == null || resumeSet.isEmpty()) return false;
        if (skill == null || skill.isEmpty()) return false;

        // 精确匹配
        if (resumeSet.contains(skill)) return true;

        // 模糊匹配：例如 "springboot" 匹配 "spring"（长度 >=3 才生效）
        for (String r : resumeSet) {
            if (r.length() >= 3 && skill.length() >= 3) {
                if (r.contains(skill) || skill.contains(r)) {
                    return true;
                }
            }
        }
        return false;
    }
}
