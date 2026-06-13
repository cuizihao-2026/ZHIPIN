package com.zhipin.controller;

import com.zhipin.common.Result;
import com.zhipin.entity.Resume;
import com.zhipin.mapper.ResumeMapper;
import com.zhipin.service.AgentService;
import com.zhipin.service.DeepSeekService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final DeepSeekService deepSeekService;
    private final AgentService agentService;
    private final ResumeMapper resumeMapper;

    public AiController(DeepSeekService deepSeekService, AgentService agentService, ResumeMapper resumeMapper) {
        this.deepSeekService = deepSeekService;
        this.agentService = agentService;
        this.resumeMapper = resumeMapper;
    }

    @PostMapping("/generate-job-description")
    public Result<Map<String, String>> generateJobDescription(@RequestBody Map<String, String> params) {
        String title = params.get("title");
        String skills = params.get("skills");
        String experience = params.get("experience");
        String education = params.get("education");
        String salaryRange = params.get("salaryRange");
        String location = params.get("location");

        if (title == null || title.isBlank()) {
            return Result.error("职位名称不能为空");
        }

        StringBuilder userMsg = new StringBuilder();
        userMsg.append("请为以下职位生成一段专业的招聘描述（200-400字），包括岗位职责和任职要求两部分：\n\n");
        userMsg.append("职位名称：").append(title).append("\n");
        if (skills != null && !skills.isBlank()) userMsg.append("技能要求：").append(skills).append("\n");
        if (experience != null && !experience.isBlank()) userMsg.append("经验要求：").append(experience).append("\n");
        if (education != null && !education.isBlank()) userMsg.append("学历要求：").append(education).append("\n");
        if (salaryRange != null && !salaryRange.isBlank()) userMsg.append("薪资范围：").append(salaryRange).append("\n");
        if (location != null && !location.isBlank()) userMsg.append("工作地点：").append(location).append("\n");

        String systemPrompt = "你是一位专业的招聘顾问，擅长撰写高质量的职位描述。请用中文回答，语言专业、简洁、有吸引力。直接输出描述内容，不要加标题或前缀。";

        String result = deepSeekService.chat(systemPrompt, userMsg.toString());
        if (result == null) {
            return Result.error("AI 生成失败，请稍后重试");
        }

        return Result.success(Map.of("description", result.trim()));
    }

    @PostMapping("/clean-resume")
    public Result<Map<String, String>> cleanResume(@RequestBody Map<String, String> params) {
        String content = params.get("content");

        if (content == null || content.isBlank()) {
            return Result.error("简历内容为空");
        }

        StringBuilder prompt = new StringBuilder();
        prompt.append("下面是一份简历的原始解析文本，包含 PDF/DOC 解析产生的噪声。");
        prompt.append("请帮我清理这份文本，要求：\n");
        prompt.append("1. 去除所有解析噪声（元信息、页码、页眉页脚、分隔符、无意义编码等）\n");
        prompt.append("2. 修正混乱的换行和空格，让段落结构清晰\n");
        prompt.append("3. 保留所有真实的简历内容（个人信息、教育背景、工作经历、技能等）\n");
        prompt.append("4. 不要增删任何真实信息，不要改写润色\n");
        prompt.append("5. 输出结果要像一份可直接阅读的简历文本，看不出 AI 处理痕迹\n\n");
        prompt.append("简历原文：\n").append(content, 0, Math.min(content.length(), 4000));

        String systemPrompt = "你是一个文本清理助手，只做格式化清理，不修改任何实质内容。";

        String result = deepSeekService.chat(systemPrompt, prompt.toString());
        if (result == null) {
            return Result.error("AI 清理失败，请稍后重试");
        }

        // 去除可能的前缀说明文字
        String cleaned = result.trim();
        // 去掉 AI 可能添加的说明头，如 "好的，清理后的简历如下："
        cleaned = cleaned.replaceAll("(?i)^(好的|以下是|清理后的|处理后的).*?[：:\n]", "").trim();

        return Result.success(Map.of("cleaned", cleaned));
    }

    @PostMapping("/analyze-resume")
    public Result<Map<String, String>> analyzeResume(@RequestBody Map<String, String> params) {
        String content = params.get("content");
        String skills = params.get("skills");

        if (content == null || content.isBlank()) {
            return Result.error("简历内容为空，无法分析");
        }

        StringBuilder userMsg = new StringBuilder();
        userMsg.append("请对以下简历进行专业诊断分析，用中文回答，包含以下四个部分（每部分用 ## 标题）：\n\n");
        userMsg.append("## 整体评估\n（1-2句话概括简历质量）\n\n");
        userMsg.append("## 技能分析\n（分析已有技能的市场竞争力，指出缺失的热门技能）\n\n");
        userMsg.append("## 优化建议\n（针对简历内容给出3-5条具体改进建议）\n\n");
        userMsg.append("## 求职竞争力评分\n（给出1-100分的评分，并简要说明理由）\n\n");
        userMsg.append("---\n简历原文：\n").append(content, 0, Math.min(content.length(), 3000));
        if (skills != null && !skills.isBlank()) {
            userMsg.append("\n\n已识别的技能标签：").append(skills);
        }

        String systemPrompt = "你是一位资深的职业规划师和简历优化专家。请用专业、客观、有建设性的语气回答，给出可操作的建议。";

        String result = deepSeekService.chat(systemPrompt, userMsg.toString());
        if (result == null) {
            return Result.error("AI 分析失败，请稍后重试");
        }

        return Result.success(Map.of("analysis", result.trim()));
    }

    @PostMapping("/optimize-profile")
    public Result<Map<String, Object>> optimizeProfile(@RequestBody Map<String, String> params) {
        String content = params.get("content");
        String currentSummary = params.getOrDefault("summary", "");
        String currentSkills = params.getOrDefault("skills", "");

        if (content == null || content.isBlank()) {
            return Result.error("简历内容为空，无法优化");
        }

        StringBuilder prompt = new StringBuilder();
        prompt.append("下面是一份简历的原始解析文本，可能包含 PDF/DOC 解析产生的无意义字符、换行混乱、元信息等噪声。");
        prompt.append("请先过滤掉这些噪声，再提取和优化个人信息。\n\n");
        prompt.append("简历原文（含可能的噪声）：\n").append(content, 0, Math.min(content.length(), 3000)).append("\n\n");
        if (!currentSummary.isBlank()) {
            prompt.append("当前个人简介：").append(currentSummary).append("\n\n");
        }
        if (!currentSkills.isBlank()) {
            prompt.append("当前技能标签：").append(currentSkills).append("\n\n");
        }

        prompt.append("请严格按照以下 JSON 格式输出（不要加任何其他文字，不要 markdown 代码块），返回以下字段：\n");
        prompt.append("{\n");
        prompt.append("  \"name\": \"姓名\",\n");
        prompt.append("  \"email\": \"邮箱\",\n");
        prompt.append("  \"phone\": \"手机号\",\n");
        prompt.append("  \"experience\": \"工作年限\",\n");
        prompt.append("  \"optimizedSummary\": \"优化后的个人简介（150字以内，只保留核心亮点，不要包含简历解析噪声）\",\n");
        prompt.append("  \"optimizedSkills\": \"优化后的技能列表，用逗号分隔\",\n");
        prompt.append("  \"changes\": \"关键修改点（简洁列出我改了什么，每条10字以内，用逗号分隔）\"\n");
        prompt.append("}\n");
        prompt.append("注意：简历中找不到的字段填空字符串，不要捏造信息。");

        String systemPrompt = "你是一位资深的简历优化专家。请严格遵守输出格式。";

        String result = deepSeekService.chat(systemPrompt, prompt.toString());
        if (result == null) {
            return Result.error("AI 优化失败，请稍后重试");
        }

        String trimmed = result.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceAll("(?s)^```\\w*\\s*", "").replaceAll("(?s)\\s*```$", "").trim();
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        try {
            resp.put("name", extractJsonStr(trimmed, "name"));
            resp.put("email", extractJsonStr(trimmed, "email"));
            resp.put("phone", extractJsonStr(trimmed, "phone"));
            resp.put("experience", extractJsonStr(trimmed, "experience"));
            resp.put("optimizedSummary", extractJsonStr(trimmed, "optimizedSummary"));
            resp.put("optimizedSkills", extractJsonStr(trimmed, "optimizedSkills"));
            resp.put("changes", extractJsonStr(trimmed, "changes"));
            resp.put("raw", trimmed);
        } catch (Exception e) {
            resp.put("raw", trimmed);
            resp.put("error", "JSON 解析失败：" + e.getMessage());
        }

        return Result.success(resp);
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/chat-recommend")
    public Result<Map<String, Object>> chatRecommend(@RequestBody Map<String, Object> params) {
        String message = (String) params.get("message");
        Number jobseekerIdNum = (Number) params.get("jobseekerId");
        List<Map<String, String>> history = (List<Map<String, String>>) params.get("history");

        if (message == null || message.isBlank()) {
            return Result.error("请输入您的问题");
        }

        // 获取用户简历信息
        String resumeSkills = "";
        String resumeExperience = "";
        if (jobseekerIdNum != null) {
            Long jobseekerId = jobseekerIdNum.longValue();
            List<Resume> resumes = resumeMapper.findByUserId(jobseekerId);
            if (!resumes.isEmpty()) {
                Resume r = resumes.get(0);
                resumeSkills = r.getSkills() != null ? r.getSkills() : "";
                resumeExperience = r.getExperience() != null ? r.getExperience() : "";
            }
        }

        // 构建系统提示
        String systemPrompt = "你是「小智」，智聘平台的 AI 求职顾问，帮助求职者找工作。\n" +
                "## 可用工具\n" +
                "- search_jobs：查询在招职位（关键词、地点、薪资等筛选）\n" +
                "- get_current_user：获取当前求职者的信息（用户ID、简历技能、经验、个人简介、简历原文等）\n" +
                "- apply_job：帮求职者投递职位（需要 job_id + jobseeker_id + 可选 resume_id）\n" +
                "## 推荐流程\n" +
                "1. 用户要求推荐时 → 先调用 search_jobs 查询匹配职位\n" +
                "2. 每次最多推荐 3 个，每条推荐用 [1][2][3] 标记，附简短理由\n" +
                "3. 搜索结果中每条记录都有 (ID:数字)，这是职位ID。用户确认投递时，调 apply_job 必须传对应职位的 ID\n" +
                "4. 若搜索结果为空 → 如实告知，建议更换关键词\n" +
                "5. 用户询问某个职位的详情（如工作内容、职责描述、职位描述等）→ 调用 search_jobs 按职位名称重新查询，从结果中的「职位描述」字段获取完整信息展示给用户。如果描述字段有值就直接展示，不要说暂未提供\n" +
                "## 投递流程\n" +
                "6. 用户表达申请意向后 → 先调 get_current_user 获取用户信息 → 展示要申请的职位并询问确认\n" +
                "7. 用户确认后 → 直接用 search_jobs 结果中的 (ID:数字) 调 apply_job，不要再调 search_jobs\n" +
                "8. 不要向用户索要用户ID，通过 get_current_user 获取\n" +
                "## 通用规则\n" +
                "9. 历史对话中如有「===== 以下为已搜索到的职位完整信息 =====」标记块，其中包含之前搜索到的职位详情（含描述），用户提问时直接从此处提取信息回答，无需重新搜索\n" +
                "10. 与求职无关的闲聊正常回答即可\n" +
                "11. 语气友好专业，全部用中文";

        // 组装消息列表
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> sysMsg = new HashMap<>();
        sysMsg.put("role", "system");
        StringBuilder sysContent = new StringBuilder(systemPrompt);
        if (jobseekerIdNum != null) {
            sysContent.append("\n\n当前用户ID: ").append(jobseekerIdNum.longValue());
        }
        if (!resumeSkills.isBlank() || !resumeExperience.isBlank()) {
            sysContent.append("\n\n求职者背景：");
            if (!resumeSkills.isBlank()) sysContent.append("技能=").append(resumeSkills).append("；");
            if (!resumeExperience.isBlank()) sysContent.append("经验=").append(resumeExperience);
        }
        sysMsg.put("content", sysContent.toString());
        messages.add(sysMsg);

        // 添加历史对话
        if (history != null) {
            for (Map<String, String> h : history) {
                String role = h.get("role");
                String content = h.get("content");
                if (role != null && content != null) {
                    Map<String, String> msg = new HashMap<>();
                    msg.put("role", role);
                    msg.put("content", content);
                    messages.add(msg);
                }
            }
        }

        // 添加当前用户消息
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", message);
        messages.add(userMsg);

        // AI 自主调用函数查询数据库
        Map<String, Object> result = deepSeekService.chatWithTools(messages, 5);
        if (result == null) {
            return Result.error("AI 回答失败，请稍后重试");
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("message", ((String) result.get("message")).trim());
        resp.put("jobs", result.getOrDefault("jobs", Collections.emptyList()));
        return Result.success(resp);
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/employer-chat")
    public Result<Map<String, Object>> employerChat(@RequestBody Map<String, Object> params) {
        String message = (String) params.get("message");
        Number employerIdNum = (Number) params.get("employerId");
        List<Map<String, String>> history = (List<Map<String, String>>) params.get("history");

        if (message == null || message.isBlank()) {
            return Result.error("请输入您的问题");
        }

        // 构建系统提示
        String systemPrompt = "你是「小智」，智聘平台的 AI 寻才助手，帮助招聘方管理招聘工作。\n" +
                "## 可用工具\n" +
                "- create_job：发布新职位（需要职位名称、描述、技能、经验、学历、地点、薪资等）\n" +
                "- list_applications：查看收到的应聘申请（可按职位或状态筛选），结果包含求职者技能、经验和完整简历内容\n" +
                "- review_application：处理应聘申请（interview=邀请面试、reject=拒绝、hire=录用），可填写备注和面试时间\n" +
                "- get_current_time：获取当前日期和时间（推算面试日期时使用）\n" +
                "- get_company_info：查询本企业信息（名称、联系人、电话、地址等），面试邀请时可获取公司地址\n" +
                "## 发布流程\n" +
                "1. 用户要发布职位 → 逐个询问职位名称、描述、技能要求、经验、学历、地点、薪资\n" +
                "2. 收集完所有信息后 → 汇总展示给用户确认 → 用户同意后调 create_job\n" +
                "3. 若已存在同名在招职位 → 告知用户避免重复发布\n" +
                "## 应聘管理流程\n" +
                "4. 用户想查看申请 → 调 list_applications 查询，结果包含申请ID、求职者姓名、技能、经验、状态\n" +
                "5. 用户想查看或处理某个具体申请人 → 调 list_applications 传入 application_id 精确查询该条记录，不要查全部再手动找\n" +
                "6. 用户想处理某条申请 → 先调 get_current_time 获取当前时间推算日期 → 邀请面试时先调 get_company_info 获取公司地址 → 确认操作意图后调 review_application（填写备注和面试时间）\n" +
                "## 通用规则\n" +
                "7. 与招聘无关的闲聊正常回答即可\n" +
                "8. 语气友好专业，全部用中文";

        // 组装消息列表
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> sysMsg = new HashMap<>();
        sysMsg.put("role", "system");
        StringBuilder sysContent = new StringBuilder(systemPrompt);
        if (employerIdNum != null) {
            sysContent.append("\n\n当前企业用户ID: ").append(employerIdNum.longValue());
        }
        sysMsg.put("content", sysContent.toString());
        messages.add(sysMsg);

        // 添加历史对话
        if (history != null) {
            for (Map<String, String> h : history) {
                String role = h.get("role");
                String content = h.get("content");
                if (role != null && content != null) {
                    Map<String, String> msg = new HashMap<>();
                    msg.put("role", role);
                    msg.put("content", content);
                    messages.add(msg);
                }
            }
        }

        // 添加当前用户消息
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", message);
        messages.add(userMsg);

        // AI 自主调用函数
        Map<String, Object> result = deepSeekService.chatWithTools(messages, 10);
        if (result == null) {
            return Result.error("AI 回答失败，请稍后重试");
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("message", ((String) result.get("message")).trim());
        resp.put("jobs", result.get("jobs"));
        resp.put("applications", result.get("applications"));
        return Result.success(resp);
    }

    /**
     * 使用 Python Agent 服务的企业对话接口
     */
    @SuppressWarnings("unchecked")
    @PostMapping("/agent/employer-chat")
    public Result<Map<String, Object>> agentEmployerChat(@RequestBody Map<String, Object> params) {
        String message = (String) params.get("message");
        Number employerIdNum = (Number) params.get("employerId");
        List<Map<String, String>> history = (List<Map<String, String>>) params.get("history");
        Boolean enableWebSearch = (Boolean) params.getOrDefault("enableWebSearch", true);
        Boolean enableThinking = (Boolean) params.getOrDefault("enableThinking", false);

        if (message == null || message.isBlank()) {
            return Result.error("请输入您的问题");
        }

        Long employerId = employerIdNum != null ? employerIdNum.longValue() : null;
        Map<String, Object> result = agentService.chat(message, employerId, history, enableWebSearch, enableThinking);

        if (result == null) {
            return Result.error("AI 回答失败，请确保 Python Agent 服务已启动（端口5000）");
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("message", ((String) result.getOrDefault("message", "")).trim());
        resp.put("jobs", result.getOrDefault("jobs", Collections.emptyList()));
        resp.put("applications", result.getOrDefault("applications", Collections.emptyList()));
        resp.put("steps", result.getOrDefault("steps", Collections.emptyList()));
        return Result.success(resp);
    }

    /**
     * 使用 Python Agent 服务的求职者对话接口
     */
    @SuppressWarnings("unchecked")
    @PostMapping("/agent/chat-recommend")
    public Result<Map<String, Object>> agentChatRecommend(@RequestBody Map<String, Object> params) {
        String message = (String) params.get("message");
        Number jobseekerIdNum = (Number) params.get("jobseekerId");
        List<Map<String, String>> history = (List<Map<String, String>>) params.get("history");
        Boolean enableWebSearch = (Boolean) params.getOrDefault("enableWebSearch", true);
        Boolean enableThinking = (Boolean) params.getOrDefault("enableThinking", false);

        if (message == null || message.isBlank()) {
            return Result.error("请输入您的问题");
        }

        Long jobseekerId = jobseekerIdNum != null ? jobseekerIdNum.longValue() : null;
        Map<String, Object> result = agentService.chatAsJobseeker(message, jobseekerId, history, enableWebSearch, enableThinking);

        if (result == null) {
            return Result.error("AI 回答失败，请确保 Python Agent 服务已启动（端口5000）");
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("message", ((String) result.getOrDefault("message", "")).trim());
        resp.put("jobs", result.getOrDefault("jobs", Collections.emptyList()));
        resp.put("steps", result.getOrDefault("steps", Collections.emptyList()));
        return Result.success(resp);
    }

    /**
     * 检查 Python Agent 服务状态
     */
    @GetMapping("/agent/health")
    public Result<Map<String, Object>> agentHealth() {
        boolean healthy = agentService.isHealthy();
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("healthy", healthy);
        resp.put("url", "http://localhost:5000");
        if (healthy) {
            return Result.success(resp);
        } else {
            return Result.error("Python Agent 服务未启动");
        }
    }

    /**
     * 简易 JSON 字符串字段提取（不依赖 JSON 库）
     */
    private String extractJsonStr(String json, String key) {
        String quote = "\"" + key + "\"";
        int idx = json.indexOf(quote);
        if (idx == -1) return "";
        int colon = json.indexOf(":", idx + quote.length());
        if (colon == -1) return "";
        String after = json.substring(colon + 1).trim();
        if (after.startsWith("\"")) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < after.length(); i++) {
                char c = after.charAt(i);
                if (c == '\\' && i + 1 < after.length()) {
                    sb.append(after.charAt(i + 1));
                    i++;
                } else if (c == '"') {
                    break;
                } else {
                    sb.append(c);
                }
            }
            return sb.toString().trim();
        }
        return "";
    }

}
