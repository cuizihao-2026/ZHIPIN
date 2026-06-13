package com.zhipin.service;

import com.zhipin.config.AiProperties;
import com.zhipin.entity.Job;
import com.zhipin.entity.JobApplication;
import com.zhipin.entity.ApplicationRecord;
import com.zhipin.entity.Resume;
import com.zhipin.entity.Employer;
import com.zhipin.mapper.JobMapper;
import com.zhipin.mapper.JobApplicationMapper;
import com.zhipin.mapper.ApplicationRecordMapper;
import com.zhipin.mapper.ResumeMapper;
import com.zhipin.mapper.EmployerMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class DeepSeekService {

    private final AiProperties aiProperties;
    private final RestTemplate restTemplate;
    private final JobMapper jobMapper;
    private final JobApplicationMapper applicationMapper;
    private final ApplicationRecordMapper applicationRecordMapper;
    private final ResumeMapper resumeMapper;
    private final EmployerMapper employerMapper;

    public DeepSeekService(AiProperties aiProperties, JobMapper jobMapper,
                           JobApplicationMapper applicationMapper,
                           ApplicationRecordMapper applicationRecordMapper,
                           ResumeMapper resumeMapper,
                           EmployerMapper employerMapper) {
        this.aiProperties = aiProperties;
        this.jobMapper = jobMapper;
        this.applicationMapper = applicationMapper;
        this.applicationRecordMapper = applicationRecordMapper;
        this.resumeMapper = resumeMapper;
        this.employerMapper = employerMapper;
        this.restTemplate = new RestTemplate();
    }

    /**
     * 多轮对话：传入完整消息列表（system + history + user）
     */
    public String chatWithHistory(List<Map<String, String>> messageList) {
        return doChat(messageList, null);
    }

    public String chat(String systemPrompt, String userMessage) {
        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            Map<String, String> sys = new HashMap<>();
            sys.put("role", "system");
            sys.put("content", systemPrompt);
            messages.add(sys);
        }
        Map<String, String> user = new HashMap<>();
        user.put("role", "user");
        user.put("content", userMessage);
        messages.add(user);
        return doChat(messages, null);
    }

    /**
     * Function Calling 对话：AI 可自主调用工具
     */
    public Map<String, Object> chatWithTools(List<Map<String, String>> stringMessages, int maxRounds) {
        List<Map<String, Object>> messages = new ArrayList<>();
        for (Map<String, String> m : stringMessages) {
            messages.add(new LinkedHashMap<>(m));
        }

        List<Map<String, Object>> tools = buildTools();

        // 去重收集所有搜索到的职位
        Set<Long> seenIds = new HashSet<>();
        List<Map<String, Object>> allJobs = new ArrayList<>();
        // 独立收集申请记录（与搜索职位分开，避免混用 [N] 索引）
        List<Map<String, Object>> allApplications = new ArrayList<>();

        for (int round = 0; round < maxRounds; round++) {
            Map<String, Object> result = callWithTools(messages, tools);
            if (result == null) return null;

            String content = (String) result.get("content");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> toolCalls = (List<Map<String, Object>>) result.get("tool_calls");

            // 没有工具调用 → 最终回复
            if (toolCalls == null || toolCalls.isEmpty()) {
                Map<String, Object> finalResp = new LinkedHashMap<>();
                String finalContent = content;
                // 把职位信息（含描述）追加到回复文本中，确保多轮对话中不丢失
                if (!allJobs.isEmpty()) {
                    StringBuilder ctx = new StringBuilder();
                    if (finalContent != null) ctx.append(finalContent);
                    ctx.append("\n\n===== 以下为已搜索到的职位完整信息（后续对话中可直接参考）=====\n");
                    for (Map<String, Object> job : allJobs) {
                        ctx.append("职位ID:").append(job.get("id"))
                           .append(" 名称:").append(job.get("title"))
                           .append(" 公司:").append(job.get("companyName"))
                           .append(" 地点:").append(job.get("location"))
                           .append(" 薪资:").append(job.get("salaryMin")).append("K-").append(job.get("salaryMax")).append("K")
                           .append(" 技能:").append(job.get("skills"))
                           .append(" 描述:").append(job.get("description"))
                           .append("\n");
                    }
                    finalContent = ctx.toString();
                }
                finalResp.put("message", finalContent);
                finalResp.put("jobs", new ArrayList<>(allJobs));
                finalResp.put("applications", new ArrayList<>(allApplications));
                return finalResp;
            }

            // 构建 assistant 消息
            Map<String, Object> assistantMsg = new LinkedHashMap<>();
            assistantMsg.put("role", "assistant");
            if (content != null) assistantMsg.put("content", content);

            List<Map<String, Object>> tcList = new ArrayList<>();
            for (Map<String, Object> tc : toolCalls) {
                Map<String, Object> tcObj = new LinkedHashMap<>();
                tcObj.put("id", tc.get("id"));
                tcObj.put("type", "function");
                Map<String, Object> funcObj = new LinkedHashMap<>();
                funcObj.put("name", tc.get("function"));
                funcObj.put("arguments", tc.get("arguments"));
                tcObj.put("function", funcObj);
                tcList.add(tcObj);
            }
            assistantMsg.put("tool_calls", tcList);
            messages.add(assistantMsg);

            // 执行工具调用
            for (Map<String, Object> tc : toolCalls) {
                String funcName = (String) tc.get("function");
                String args = (String) tc.get("arguments");
                Map<String, Object> resultMap = executeFunction(funcName, args);

                Map<String, Object> toolMsg = new LinkedHashMap<>();
                toolMsg.put("role", "tool");
                toolMsg.put("tool_call_id", tc.get("id"));
                toolMsg.put("content", resultMap.get("text"));
                messages.add(toolMsg);

                // 收集职位，按 ID 去重
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> execJobs = (List<Map<String, Object>>) resultMap.get("jobs");
                if (execJobs != null) {
                    for (Map<String, Object> job : execJobs) {
                        // 有 applicationId 的是申请记录，单独收集
                        if (job.containsKey("applicationId") && job.get("applicationId") != null) {
                            allApplications.add(job);
                            continue;
                        }
                        Object idObj = job.get("id");
                        if (idObj instanceof Number && seenIds.add(((Number) idObj).longValue())) {
                            allJobs.add(job);
                        }
                    }
                }
            }
        }

        // 达到最大轮次
        Map<String, Object> result = callWithTools(messages, tools);
        if (result == null) return null;
        Map<String, Object> finalResp = new LinkedHashMap<>();
        String finalContent = (String) result.get("content");
        if (!allJobs.isEmpty()) {
            StringBuilder ctx = new StringBuilder();
            if (finalContent != null) ctx.append(finalContent);
            ctx.append("\n\n===== 以下为已搜索到的职位完整信息（后续对话中可直接参考）=====\n");
            for (Map<String, Object> job : allJobs) {
                ctx.append("职位ID:").append(job.get("id"))
                   .append(" 名称:").append(job.get("title"))
                   .append(" 公司:").append(job.get("companyName"))
                   .append(" 地点:").append(job.get("location"))
                   .append(" 薪资:").append(job.get("salaryMin")).append("K-").append(job.get("salaryMax")).append("K")
                   .append(" 技能:").append(job.get("skills"))
                   .append(" 描述:").append(job.get("description"))
                   .append("\n");
            }
            finalContent = ctx.toString();
        }
        finalResp.put("message", finalContent);
        finalResp.put("jobs", new ArrayList<>(allJobs));
        finalResp.put("applications", new ArrayList<>(allApplications));
        return finalResp;
    }

    private Map<String, Object> buildSearchJobsTool() {
        Map<String, Object> searchJobsFunc = new LinkedHashMap<>();
        searchJobsFunc.put("type", "function");
        Map<String, Object> funcDef = new LinkedHashMap<>();
        funcDef.put("name", "search_jobs");
        funcDef.put("description", "根据条件从数据库查询在招职位，返回结果包含：职位名称、公司名、薪资、地点、技能要求、经验要求、职位描述。用户询问职位详情时，请从结果中提取描述信息告知用户。");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();

        Map<String, Object> keyword = new LinkedHashMap<>();
        keyword.put("type", "string");
        keyword.put("description", "搜索关键词，如职位名称、技能等");
        props.put("keyword", keyword);

        Map<String, Object> location = new LinkedHashMap<>();
        location.put("type", "string");
        location.put("description", "工作地点，如 北京、上海、深圳");
        props.put("location", location);

        Map<String, Object> experience = new LinkedHashMap<>();
        experience.put("type", "string");
        experience.put("description", "经验要求，如 1-3年、3-5年、5-10年");
        props.put("experience", experience);

        Map<String, Object> education = new LinkedHashMap<>();
        education.put("type", "string");
        education.put("description", "学历要求，如 本科、硕士、大专");
        props.put("education", education);

        Map<String, Object> minSalary = new LinkedHashMap<>();
        minSalary.put("type", "number");
        minSalary.put("description", "最低薪资(K/月)");
        props.put("min_salary", minSalary);

        Map<String, Object> limit = new LinkedHashMap<>();
        limit.put("type", "number");
        limit.put("description", "返回结果数量上限，默认10");
        props.put("limit", limit);

        params.put("properties", props);
        funcDef.put("parameters", params);
        searchJobsFunc.put("function", funcDef);
        return searchJobsFunc;
    }

    private Map<String, Object> executeFunction(String funcName, String argsJson) {
        if ("search_jobs".equals(funcName)) {
            return executeSearchJobs(argsJson);
        }
        if ("apply_job".equals(funcName)) {
            return executeApplyJob(argsJson);
        }
        if ("get_current_user".equals(funcName)) {
            return executeGetCurrentUser(argsJson);
        }
        if ("create_job".equals(funcName)) {
            return executeCreateJob(argsJson);
        }
        if ("list_applications".equals(funcName)) {
            return executeListApplications(argsJson);
        }
        if ("review_application".equals(funcName)) {
            return executeReviewApplication(argsJson);
        }
        if ("get_current_time".equals(funcName)) {
            return executeGetCurrentTime(argsJson);
        }
        if ("get_company_info".equals(funcName)) {
            return executeGetCompanyInfo(argsJson);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("text", "未知函数: " + funcName);
        result.put("jobs", Collections.emptyList());
        return result;
    }

    private Map<String, Object> executeCreateJob(String argsJson) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Long employerId = Long.parseLong(extractJsonValue(argsJson, "employer_id"));
            String title = extractJsonValue(argsJson, "title");
            String description = extractJsonValue(argsJson, "description");
            String skills = extractJsonValue(argsJson, "skills");
            String experience = extractJsonValue(argsJson, "experience");
            String education = extractJsonValue(argsJson, "education");
            String location = extractJsonValue(argsJson, "location");
            Integer salaryMin = extractJsonInt(argsJson, "salary_min");
            Integer salaryMax = extractJsonInt(argsJson, "salary_max");

            if (title == null || title.isBlank()) {
                result.put("text", "职位名称不能为空");
                result.put("jobs", Collections.emptyList());
                return result;
            }

            // 先搜索是否已有同名职位（避免重复发布）
            List<Job> existing = jobMapper.findByEmployerId(employerId);
            for (Job j : existing) {
                if (j.getTitle() != null && j.getTitle().equals(title.trim()) && j.getStatus() == 1) {
                    result.put("text", "您已发布过同名职位「" + title + "」，请勿重复发布");
                    result.put("jobs", Collections.emptyList());
                    return result;
                }
            }

            Job job = new Job();
            job.setEmployerId(employerId);
            job.setTitle(title.trim());
            job.setDescription(description != null ? description.trim() : "");
            job.setSkills(skills != null ? skills.trim() : "");
            job.setExperience(experience != null ? experience.trim() : "");
            job.setEducation(education != null ? education.trim() : "");
            job.setLocation(location != null ? location.trim() : "");
            job.setSalaryMin(salaryMin);
            job.setSalaryMax(salaryMax);
            job.setStatus(1);
            job.setDeleted(0);
            jobMapper.insert(job);

            result.put("text", "职位发布成功！职位ID: " + job.getId() + "，职位名称：" + job.getTitle());
            result.put("jobs", Collections.emptyList());
        } catch (NumberFormatException e) {
            result.put("text", "参数格式错误，请检查企业ID");
            result.put("jobs", Collections.emptyList());
        } catch (Exception e) {
            result.put("text", "发布失败: " + e.getMessage());
            result.put("jobs", Collections.emptyList());
        }
        return result;
    }

    private Map<String, Object> executeListApplications(String argsJson) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Long employerId = Long.parseLong(extractJsonValue(argsJson, "employer_id"));
            String jobIdStr = extractJsonValue(argsJson, "job_id");
            String statusFilter = extractJsonValue(argsJson, "status");
            String applicationIdStr = extractJsonValue(argsJson, "application_id");

            List<JobApplication> apps;
            if (applicationIdStr != null && !applicationIdStr.isEmpty()) {
                // 按申请ID精确查询单条记录
                JobApplication single = applicationMapper.findById(Long.parseLong(applicationIdStr));
                apps = new ArrayList<>();
                if (single != null) apps.add(single);
            } else if (jobIdStr != null && !jobIdStr.isEmpty()) {
                apps = applicationMapper.findByJobId(Long.parseLong(jobIdStr));
            } else {
                apps = applicationMapper.findByEmployerId(employerId);
            }

            StringBuilder sb = new StringBuilder();
            if (apps.isEmpty()) {
                sb.append("暂无应聘记录。");
            } else {
                sb.append("共找到 ").append(apps.size()).append(" 条应聘记录：\n\n");
                for (int i = 0; i < apps.size(); i++) {
                    JobApplication a = apps.get(i);
                    if (statusFilter != null && !statusFilter.isEmpty()) {
                        int filterStatus = Integer.parseInt(statusFilter);
                        if (a.getStatus() != null && a.getStatus() != filterStatus) continue;
                    }

                    String statusLabel;
                    switch (a.getStatus() != null ? a.getStatus() : 0) {
                        case 1: statusLabel = "待查看"; break;
                        case 2: statusLabel = "已查看"; break;
                        case 3: statusLabel = "面试邀请"; break;
                        case 4: statusLabel = "不合适"; break;
                        case 5: statusLabel = "已录用"; break;
                        case 6: statusLabel = "已取消"; break;
                        default: statusLabel = "未知";
                    }

                    sb.append("[").append(i + 1).append("] 申请ID:").append(a.getId())
                            .append(" | 职位:").append(a.getJobTitle() != null ? a.getJobTitle() : "未知")
                            .append(" | 求职者:").append(a.getJobseekerName() != null ? a.getJobseekerName() : "未知")
                            .append(" | 状态:").append(statusLabel);
                    if (a.getResumeSkills() != null && !a.getResumeSkills().isEmpty()) {
                        sb.append(" | 技能:").append(a.getResumeSkills());
                    }
                    if (a.getResumeExperience() != null && !a.getResumeExperience().isEmpty()) {
                        sb.append(" | 经验:").append(a.getResumeExperience());
                    }
                    if (a.getResumeContent() != null && !a.getResumeContent().isBlank()) {
                        sb.append("\n   简历内容：").append(a.getResumeContent().substring(0, Math.min(a.getResumeContent().length(), 10000)));
                    }
                    sb.append("\n");
                }
            }

            result.put("text", sb.toString());
            // 返回结构化申请数据，便于前端渲染卡片
            List<Map<String, Object>> appList = new ArrayList<>();
            for (JobApplication a : apps) {
                if (statusFilter != null && !statusFilter.isEmpty()) {
                    int filterStatus = Integer.parseInt(statusFilter);
                    if (a.getStatus() != null && a.getStatus() != filterStatus) continue;
                }
                Map<String, Object> am = new LinkedHashMap<>();
                am.put("id", a.getId());
                am.put("applicationId", a.getId());
                am.put("jobseekerName", a.getJobseekerName());
                am.put("jobTitle", a.getJobTitle());
                am.put("jobId", a.getJobId());
                am.put("status", a.getStatus());
                am.put("skills", a.getResumeSkills());
                am.put("experience", a.getResumeExperience());
                am.put("employerNote", a.getEmployerNote());
                am.put("interviewTime", a.getInterviewTime());
                am.put("createdAt", a.getCreatedAt());
                appList.add(am);
            }
            result.put("jobs", appList);
        } catch (NumberFormatException e) {
            result.put("text", "参数格式错误");
            result.put("jobs", Collections.emptyList());
        } catch (Exception e) {
            result.put("text", "查询应聘记录失败: " + e.getMessage());
            result.put("jobs", Collections.emptyList());
        }
        return result;
    }

    private Map<String, Object> executeReviewApplication(String argsJson) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Long applicationId = Long.parseLong(extractJsonValue(argsJson, "application_id"));
            String action = extractJsonValue(argsJson, "action");
            String note = extractJsonValue(argsJson, "note");
            String interviewTimeStr = extractJsonValue(argsJson, "interview_time");

            JobApplication app = applicationMapper.findById(applicationId);
            if (app == null) {
                result.put("text", "应聘记录不存在");
                result.put("jobs", Collections.emptyList());
                return result;
            }

            int newStatus;
            String actionLabel;
            switch (action) {
                case "approve":
                case "interview":
                    newStatus = 3;
                    actionLabel = "面试邀请";
                    break;
                case "reject":
                    newStatus = 4;
                    actionLabel = "不合适";
                    break;
                case "hire":
                    newStatus = 5;
                    actionLabel = "已录用";
                    break;
                default:
                    result.put("text", "无效操作，支持: interview(面试邀请), reject(拒绝), hire(录用)");
                    result.put("jobs", Collections.emptyList());
                    return result;
            }

            // 更新状态 + 备注 + 面试时间
            app.setStatus(newStatus);
            if (note != null && !note.isEmpty()) {
                app.setEmployerNote(note);
            }
            if (interviewTimeStr != null && !interviewTimeStr.isEmpty()) {
                try {
                    app.setInterviewTime(LocalDateTime.parse(interviewTimeStr.replace(" ", "T")));
                } catch (Exception ignored) {}
            }
            applicationMapper.update(app);

            StringBuilder sb = new StringBuilder();
            sb.append("操作成功！已将求职者「")
                    .append(app.getJobseekerName() != null ? app.getJobseekerName() : "未知")
                    .append("」的申请状态更新为「").append(actionLabel).append("」");
            if (note != null && !note.isEmpty()) {
                sb.append("，备注：").append(note);
            }
            if (interviewTimeStr != null && !interviewTimeStr.isEmpty()) {
                sb.append("，面试时间：").append(interviewTimeStr);
            }

            result.put("text", sb.toString());
            result.put("jobs", Collections.emptyList());
        } catch (NumberFormatException e) {
            result.put("text", "参数格式错误");
            result.put("jobs", Collections.emptyList());
        } catch (Exception e) {
            result.put("text", "操作失败: " + e.getMessage());
            result.put("jobs", Collections.emptyList());
        }
        return result;
    }

    private Map<String, Object> executeGetCurrentTime(String argsJson) {
        Map<String, Object> result = new LinkedHashMap<>();
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        String formatted = now.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        result.put("text", "当前时间：" + formatted + "（星期" + getChineseWeekday(now.getDayOfWeek().getValue()) + "）");
        result.put("jobs", Collections.emptyList());
        return result;
    }

    private String getChineseWeekday(int day) {
        String[] weekdays = {"", "一", "二", "三", "四", "五", "六", "日"};
        return day >= 1 && day <= 7 ? weekdays[day] : "";
    }

    private Map<String, Object> executeGetCompanyInfo(String argsJson) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Long employerId = Long.parseLong(extractJsonValue(argsJson, "employer_id"));
            Employer employer = employerMapper.findById(employerId);
            if (employer == null) {
                result.put("text", "企业信息不存在");
                result.put("jobs", Collections.emptyList());
                return result;
            }

            StringBuilder sb = new StringBuilder();
            sb.append("企业信息如下：\n");
            sb.append("- 企业名称：").append(nullToDash(employer.getCompanyName())).append("\n");
            sb.append("- 联系人：").append(nullToDash(employer.getContactName())).append("\n");
            sb.append("- 联系电话：").append(nullToDash(employer.getPhone())).append("\n");
            sb.append("- 电子邮箱：").append(nullToDash(employer.getEmail())).append("\n");
            sb.append("- 公司地址：").append(nullToDash(employer.getAddress())).append("\n");
            sb.append("- 所属行业：").append(nullToDash(employer.getIndustry())).append("\n");
            sb.append("- 公司规模：").append(nullToDash(employer.getScale())).append("\n");
            sb.append("- 公司简介：").append(nullToDash(employer.getDescription()));

            result.put("text", sb.toString());
            result.put("jobs", Collections.emptyList());
        } catch (NumberFormatException e) {
            result.put("text", "参数格式错误");
            result.put("jobs", Collections.emptyList());
        } catch (Exception e) {
            result.put("text", "查询企业信息失败: " + e.getMessage());
            result.put("jobs", Collections.emptyList());
        }
        return result;
    }

    private String nullToDash(String s) {
        return s != null && !s.isBlank() ? s : "-";
    }

    private Map<String, Object> executeGetCurrentUser(String argsJson) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Long userId = Long.parseLong(extractJsonValue(argsJson, "user_id"));
            List<Resume> resumes = resumeMapper.findByUserId(userId);
            StringBuilder sb = new StringBuilder();
            sb.append("当前用户信息：\n");
            sb.append("- 用户ID: ").append(userId).append("\n");
            if (!resumes.isEmpty()) {
                Resume r = resumes.get(0);
                sb.append("- 姓名: ").append(r.getName() != null ? r.getName() : "未设置").append("\n");
                sb.append("- 邮箱: ").append(r.getEmail() != null ? r.getEmail() : "未设置").append("\n");
                sb.append("- 电话: ").append(r.getPhone() != null ? r.getPhone() : "未设置").append("\n");
                sb.append("- 工作年限: ").append(r.getExperience() != null ? r.getExperience() : "未设置").append("\n");
                sb.append("- 个人简介: ").append(r.getSummary() != null ? r.getSummary() : "未设置").append("\n");
                sb.append("- 技能: ").append(r.getSkills() != null ? r.getSkills() : "未设置").append("\n");
                sb.append("- 简历ID: ").append(r.getId()).append("\n");
                if (r.getContent() != null && !r.getContent().isBlank()) {
                    sb.append("- 简历原文：").append(r.getContent().substring(0, Math.min(r.getContent().length(), 1000))).append("\n");
                }
            } else {
                sb.append("提示：该用户尚未上传简历\n");
            }
            result.put("text", sb.toString());
            result.put("jobs", Collections.emptyList());
        } catch (NumberFormatException e) {
            result.put("text", "用户ID格式错误");
            result.put("jobs", Collections.emptyList());
        }
        return result;
    }

    /**
     * 执行 apply_job 函数，投递职位
     */
    private Map<String, Object> executeApplyJob(String argsJson) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Long jobId = Long.parseLong(extractJsonValue(argsJson, "job_id"));
            Long jobseekerId = Long.parseLong(extractJsonValue(argsJson, "jobseeker_id"));
            Long resumeId = null;
            String resumeStr = extractJsonValue(argsJson, "resume_id");
            if (resumeStr != null && !resumeStr.isEmpty()) {
                resumeId = Long.parseLong(resumeStr);
            }

            // 检查是否已投递
            JobApplication existing = applicationMapper.findByJobseekerAndJob(jobseekerId, jobId);
            if (existing != null) {
                result.put("text", "您已投递过该职位");
                result.put("applied", false);
                return result;
            }

            // 查找职位
            Job job = jobMapper.findById(jobId);
            if (job == null) {
                result.put("text", "职位不存在");
                result.put("applied", false);
                return result;
            }
            if (job.getStatus() == null || job.getStatus() != 1) {
                result.put("text", "该职位已下架，无法投递");
                result.put("applied", false);
                return result;
            }

            // 创建投递
            JobApplication application = new JobApplication();
            application.setJobseekerId(jobseekerId);
            application.setJobId(jobId);
            application.setEmployerId(job.getEmployerId());
            application.setResumeId(resumeId);
            application.setStatus(1);
            application.setDeleted(0);
            applicationMapper.insert(application);

            // 写入申请记录
            try {
                ApplicationRecord record = new ApplicationRecord();
                record.setJobseekerId(jobseekerId);
                record.setJobId(jobId);
                record.setEmployerId(job.getEmployerId());
                applicationRecordMapper.insert(record);
            } catch (Exception ignored) {}

            StringBuilder msgBuilder = new StringBuilder();
            msgBuilder.append("已成功投递职位：「").append(job.getTitle() != null ? job.getTitle() : "").append("」");
            if (job.getCompanyName() != null) {
                msgBuilder.append(" - ").append(job.getCompanyName());
            }
            msgBuilder.append("\n\n职位详情如下：\n");
            msgBuilder.append("职位名称：").append(job.getTitle() != null ? job.getTitle() : "").append("\n");
            msgBuilder.append("公司名称：").append(job.getCompanyName() != null ? job.getCompanyName() : "").append("\n");
            msgBuilder.append("薪资范围：").append(job.getSalaryMin() != null ? job.getSalaryMin() : "?").append("K-").append(job.getSalaryMax() != null ? job.getSalaryMax() : "?").append("K/月\n");
            msgBuilder.append("工作地点：").append(job.getLocation() != null ? job.getLocation() : "").append("\n");
            msgBuilder.append("技能要求：").append(job.getSkills() != null ? job.getSkills() : "").append("\n");
            msgBuilder.append("经验要求：").append(job.getExperience() != null ? job.getExperience() : "").append("\n");
            msgBuilder.append("职位描述：").append(job.getDescription() != null && !job.getDescription().isBlank() ? job.getDescription() : "暂无详细描述");

            result.put("text", msgBuilder.toString());
            result.put("applied", true);
            result.put("jobTitle", job.getTitle());
            result.put("companyName", job.getCompanyName());
        } catch (NumberFormatException e) {
            result.put("text", "参数格式错误，请检查职位ID和用户ID");
            result.put("applied", false);
        } catch (DuplicateKeyException e) {
            result.put("text", "您已投递过该职位");
            result.put("applied", false);
        } catch (Exception e) {
            result.put("text", "投递失败: " + e.getMessage());
            result.put("applied", false);
        }
        return result;
    }

    private List<Map<String, Object>> buildTools() {
        return Arrays.asList(buildSearchJobsTool(), buildApplyJobTool(), buildGetCurrentUserTool(), buildCreateJobTool(), buildListApplicationsTool(), buildReviewApplicationTool(), buildGetCurrentTimeTool(), buildGetCompanyInfoTool());
    }

    private Map<String, Object> buildGetCurrentTimeTool() {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        Map<String, Object> funcDef = new LinkedHashMap<>();
        funcDef.put("name", "get_current_time");
        funcDef.put("description", "获取当前的日期和时间（含星期），可用来确定当天日期、推算面试日期等");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        params.put("properties", new LinkedHashMap<>());
        params.put("required", Collections.emptyList());
        funcDef.put("parameters", params);
        tool.put("function", funcDef);
        return tool;
    }

    private Map<String, Object> buildGetCompanyInfoTool() {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        Map<String, Object> funcDef = new LinkedHashMap<>();
        funcDef.put("name", "get_company_info");
        funcDef.put("description", "查询当前企业的详细信息，包括企业名称、联系人、电话、邮箱、地址、行业、规模等。在发送面试邀请时调用此函数获取公司地址等信息。");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> employerId = new LinkedHashMap<>();
        employerId.put("type", "number");
        employerId.put("description", "企业用户ID（必填）");
        props.put("employer_id", employerId);
        params.put("properties", props);
        params.put("required", Collections.singletonList("employer_id"));
        funcDef.put("parameters", params);
        tool.put("function", funcDef);
        return tool;
    }

    private Map<String, Object> buildListApplicationsTool() {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        Map<String, Object> funcDef = new LinkedHashMap<>();
        funcDef.put("name", "list_applications");
        funcDef.put("description", "查询企业收到的应聘申请列表，可按职位、状态或申请ID筛选。查询结果包含申请ID、职位名称、求职者姓名、技能、经验、状态等。用户想查看具体某个人时，传入 application_id 精确查询。" );
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> employerId = new LinkedHashMap<>();
        employerId.put("type", "number");
        employerId.put("description", "企业用户ID（必填）");
        props.put("employer_id", employerId);
        Map<String, Object> jobId = new LinkedHashMap<>();
        jobId.put("type", "number");
        jobId.put("description", "职位ID（可选，筛选某个职位的申请）");
        props.put("job_id", jobId);
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("type", "number");
        status.put("description", "状态筛选（可选）：1=待查看 3=面试邀请 4=不合适 5=已录用");
        props.put("status", status);
        Map<String, Object> applicationId = new LinkedHashMap<>();
        applicationId.put("type", "number");
        applicationId.put("description", "申请ID（可选），精确查询某条申请记录，如用户想查看/处理某个具体申请人时传入");
        props.put("application_id", applicationId);
        params.put("properties", props);
        List<String> required = Collections.singletonList("employer_id");
        params.put("required", required);
        funcDef.put("parameters", params);
        tool.put("function", funcDef);
        return tool;
    }

    private Map<String, Object> buildReviewApplicationTool() {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        Map<String, Object> funcDef = new LinkedHashMap<>();
        funcDef.put("name", "review_application");
        funcDef.put("description", "处理应聘申请：邀请面试、拒绝、录用。调用前必须先向用户确认操作。");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> applicationId = new LinkedHashMap<>();
        applicationId.put("type", "number");
        applicationId.put("description", "申请ID（从list_applications结果中获取）");
        props.put("application_id", applicationId);
        Map<String, Object> action = new LinkedHashMap<>();
        action.put("type", "string");
        action.put("description", "操作类型：interview(邀请面试) reject(拒绝/不合适) hire(录用)");
        props.put("action", action);
        Map<String, Object> note = new LinkedHashMap<>();
        note.put("type", "string");
        note.put("description", "备注说明，邀请面试时可填写面试要求或说明（可选）");
        props.put("note", note);
        Map<String, Object> interviewTime = new LinkedHashMap<>();
        interviewTime.put("type", "string");
        interviewTime.put("description", "面试时间，格式 yyyy-MM-dd HH:mm，仅在 action=interview 时可填写（可选）");
        props.put("interview_time", interviewTime);
        params.put("properties", props);
        List<String> required = Arrays.asList("application_id", "action");
        params.put("required", required);
        funcDef.put("parameters", params);
        tool.put("function", funcDef);
        return tool;
    }

    private Map<String, Object> buildCreateJobTool() {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        Map<String, Object> funcDef = new LinkedHashMap<>();
        funcDef.put("name", "create_job");
        funcDef.put("description", "帮招聘方发布一个职位。调用前必须先向用户确认所有职位信息，获得明确同意后才能执行。");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();

        Map<String, Object> employerId = new LinkedHashMap<>();
        employerId.put("type", "number");
        employerId.put("description", "企业用户ID");
        props.put("employer_id", employerId);

        Map<String, Object> title = new LinkedHashMap<>();
        title.put("type", "string");
        title.put("description", "职位名称");
        props.put("title", title);

        Map<String, Object> description = new LinkedHashMap<>();
        description.put("type", "string");
        description.put("description", "职位描述（岗位职责、任职要求等）");
        props.put("description", description);

        Map<String, Object> skills = new LinkedHashMap<>();
        skills.put("type", "string");
        skills.put("description", "技能要求，用逗号分隔");
        props.put("skills", skills);

        Map<String, Object> experience = new LinkedHashMap<>();
        experience.put("type", "string");
        experience.put("description", "经验要求，如 1-3年、3-5年");
        props.put("experience", experience);

        Map<String, Object> education = new LinkedHashMap<>();
        education.put("type", "string");
        education.put("description", "学历要求，如 本科、硕士");
        props.put("education", education);

        Map<String, Object> location = new LinkedHashMap<>();
        location.put("type", "string");
        location.put("description", "工作地点");
        props.put("location", location);

        Map<String, Object> salaryMin = new LinkedHashMap<>();
        salaryMin.put("type", "number");
        salaryMin.put("description", "最低薪资(K/月)");
        props.put("salary_min", salaryMin);

        Map<String, Object> salaryMax = new LinkedHashMap<>();
        salaryMax.put("type", "number");
        salaryMax.put("description", "最高薪资(K/月)");
        props.put("salary_max", salaryMax);

        params.put("properties", props);
        List<String> required = Arrays.asList("employer_id", "title");
        params.put("required", required);
        funcDef.put("parameters", params);
        tool.put("function", funcDef);
        return tool;
    }

    private Map<String, Object> buildGetCurrentUserTool() {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        Map<String, Object> funcDef = new LinkedHashMap<>();
        funcDef.put("name", "get_current_user");
        funcDef.put("description", "获取当前求职者的个人信息（用户ID、姓名、邮箱、电话、简历等），用于自动填充用户信息而不需要询问用户");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> userId = new LinkedHashMap<>();
        userId.put("type", "number");
        userId.put("description", "求职者的用户ID，从对话上下文中获取");
        props.put("user_id", userId);
        params.put("properties", props);
        List<String> required = Collections.singletonList("user_id");
        params.put("required", required);
        funcDef.put("parameters", params);
        tool.put("function", funcDef);
        return tool;
    }

    private Map<String, Object> buildApplyJobTool() {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        Map<String, Object> funcDef = new LinkedHashMap<>();
        funcDef.put("name", "apply_job");
        funcDef.put("description", "帮求职者投递申请一个职位。调用前必须先向用户确认是否要申请，获得用户明确同意后才能执行。执行成功后会返回该职位的详细信息（含职位描述），可供展示给用户。");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();

        Map<String, Object> jobId = new LinkedHashMap<>();
        jobId.put("type", "number");
        jobId.put("description", "职位ID（从搜索结果的id字段获取）");
        props.put("job_id", jobId);

        Map<String, Object> jobseekerId = new LinkedHashMap<>();
        jobseekerId.put("type", "number");
        jobseekerId.put("description", "求职者用户ID");
        props.put("jobseeker_id", jobseekerId);

        Map<String, Object> resumeId = new LinkedHashMap<>();
        resumeId.put("type", "number");
        resumeId.put("description", "简历ID（可选，不传则默认投递不带简历）");
        props.put("resume_id", resumeId);

        params.put("properties", props);
        List<String> required = Arrays.asList("job_id", "jobseeker_id");
        params.put("required", required);
        funcDef.put("parameters", params);
        tool.put("function", funcDef);
        return tool;
    }

    /**
     * 执行 search_jobs 函数，返回文本描述 + 职位列表
     */
    private Map<String, Object> executeSearchJobs(String argsJson) {
        Map<String, Object> result = new LinkedHashMap<>();

        try {
            // 手动解析简单 JSON
            String keyword = extractJsonValue(argsJson, "keyword");
            String location = extractJsonValue(argsJson, "location");
            String experience = extractJsonValue(argsJson, "experience");
            String education = extractJsonValue(argsJson, "education");
            Integer minSalary = extractJsonInt(argsJson, "min_salary");
            Integer limit = extractJsonInt(argsJson, "limit");
            if (limit == null) limit = 10;

            // 如果有其他条件，用 keyword 传空也能搜
            List<Job> jobs = jobMapper.searchForTool(keyword, location, experience, education, minSalary, limit);

            StringBuilder sb = new StringBuilder();
            List<Map<String, Object>> jobList = new ArrayList<>();
            for (int i = 0; i < jobs.size(); i++) {
                Job j = jobs.get(i);
                sb.append(String.format("[%d] (ID:%d) %s | %s | %s-%sK/月 | %s | 要求：%s\n",
                        i + 1, j.getId(), j.getTitle(),
                        j.getCompanyName() != null ? j.getCompanyName() : "未知公司",
                        j.getSalaryMin() != null ? j.getSalaryMin() : "?",
                        j.getSalaryMax() != null ? j.getSalaryMax() : "?",
                        j.getLocation() != null ? j.getLocation() : "未知",
                        j.getExperience() != null ? j.getExperience() : "不限"));
                sb.append("   技能要求：").append(j.getSkills() != null ? j.getSkills() : "无").append("\n");
                sb.append("   职位描述：").append(j.getDescription() != null && !j.getDescription().isBlank() ? j.getDescription().substring(0, Math.min(j.getDescription().length(), 10000)) : "暂无详细描述").append("\n");

                Map<String, Object> jm = new LinkedHashMap<>();
                jm.put("id", j.getId());
                jm.put("title", j.getTitle());
                jm.put("companyName", j.getCompanyName());
                jm.put("salaryMin", j.getSalaryMin());
                jm.put("salaryMax", j.getSalaryMax());
                jm.put("location", j.getLocation());
                jm.put("experience", j.getExperience());
                jm.put("skills", j.getSkills());
                jm.put("description", j.getDescription());
                jobList.add(jm);
            }

            if (jobs.isEmpty()) {
                sb.append("未找到匹配的职位。");
            }

            result.put("text", sb.toString());
            result.put("jobs", jobList);
        } catch (Exception e) {
            result.put("text", "查询职位时出错: " + e.getMessage());
            result.put("jobs", Collections.emptyList());
        }
        return result;
    }

    /**
     * 发送带 tools 的 API 请求，返回消息内容 + tool_calls
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> callWithTools(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        String url = aiProperties.getBaseUrl() + "/v1/chat/completions";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(aiProperties.getApiKey());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", aiProperties.getModel());
        body.put("temperature", 0.7);
        body.put("max_tokens", 4000);
        body.put("messages", messages);
        body.put("tools", tools);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url, HttpMethod.POST, request,
                    (Class<Map<String, Object>>) (Class<?>) Map.class);
            Map<String, Object> respBody = response.getBody();
            if (respBody == null) return null;

            List<Map<String, Object>> choices = (List<Map<String, Object>>) respBody.get("choices");
            if (choices == null || choices.isEmpty()) return null;

            Map<String, Object> msg = (Map<String, Object>) choices.get(0).get("message");
            if (msg == null) return null;

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("content", msg.get("content"));

            // 解析 tool_calls
            List<Map<String, Object>> rawToolCalls = (List<Map<String, Object>>) msg.get("tool_calls");
            if (rawToolCalls != null && !rawToolCalls.isEmpty()) {
                List<Map<String, Object>> parsed = new ArrayList<>();
                for (Map<String, Object> tc : rawToolCalls) {
                    Map<String, Object> call = new LinkedHashMap<>();
                    call.put("id", tc.get("id"));
                    call.put("type", tc.get("type"));
                    Map<String, Object> func = (Map<String, Object>) tc.get("function");
                    if (func != null) {
                        call.put("function", func.get("name"));
                        call.put("arguments", func.get("arguments")); // 原始 JSON 字符串
                    }
                    parsed.add(call);
                }
                result.put("tool_calls", parsed);
            }

            // 顺便提取职位列表（如果有 content 且包含 [数字]）
            String content = (String) msg.get("content");
            if (content != null) {
                result.put("jobs", Collections.emptyList());
            }

            return result;
        } catch (Exception e) {
            System.err.println("[DeepSeek API] 调用失败: " + e.getMessage());
            return null;
        }
    }

    // ====== 辅助方法 ======

    private String extractJsonValue(String json, String key) {
        String quote = "\"" + key + "\"";
        int idx = json.indexOf(quote);
        if (idx == -1) return null;
        int colon = json.indexOf(":", idx + quote.length());
        if (colon == -1) return null;
        String after = json.substring(colon + 1).trim();
        if (after.startsWith("\"")) {
            int end = after.indexOf("\"", 1);
            return end > 1 ? after.substring(1, end) : null;
        }
        // 数字或布尔
        int end = after.indexOf(",");
        if (end == -1) end = after.indexOf("}");
        if (end == -1) end = after.indexOf("]");
        if (end == -1) end = after.length();
        String val = after.substring(0, end).trim();
        return val.equals("null") ? null : val;
    }

    private Integer extractJsonInt(String json, String key) {
        String val = extractJsonValue(json, key);
        if (val == null) return null;
        try { return Integer.parseInt(val); } catch (NumberFormatException e) { return null; }
    }

    private String doChat(List<Map<String, String>> messages, List<Map<String, Object>> tools) {
        String url = aiProperties.getBaseUrl() + "/v1/chat/completions";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(aiProperties.getApiKey());

        Map<String, Object> body = new HashMap<>();
        body.put("model", aiProperties.getModel());
        body.put("temperature", 0.7);
        body.put("max_tokens", 2000);
        body.put("messages", messages);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        @SuppressWarnings("unchecked")
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url, HttpMethod.POST, request,
                (Class<Map<String, Object>>) (Class<?>) Map.class);
        try {
            Map<String, Object> respBody = response.getBody();
            if (respBody == null) return null;

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices = (List<Map<String, Object>>) respBody.get("choices");
            if (choices == null || choices.isEmpty()) return null;

            @SuppressWarnings("unchecked")
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            if (message == null) return null;

            return (String) message.get("content");
        } catch (Exception e) {
            System.err.println("[DeepSeek API] 调用失败: " + e.getMessage());
            return null;
        }
    }
}
