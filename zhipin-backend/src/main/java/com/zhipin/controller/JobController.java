package com.zhipin.controller;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.pagehelper.PageHelper;
import com.zhipin.common.PageResult;
import com.zhipin.common.Result;
import com.zhipin.entity.Job;
import com.zhipin.entity.Resume;
import com.zhipin.mapper.JobApplicationMapper;
import com.zhipin.mapper.JobMapper;
import com.zhipin.mapper.ResumeMapper;
import com.zhipin.util.SkillMatcher;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/job")
public class JobController {

    private final JobMapper jobMapper;
    private final ResumeMapper resumeMapper;
    private final JobApplicationMapper applicationMapper;
    private final Cache<Long, List<Map<String, Object>>> recommendCache;
    private final Cache<String, Integer> matchScoreCache;

    public JobController(JobMapper jobMapper, ResumeMapper resumeMapper,
                         JobApplicationMapper applicationMapper,
                         Cache<Long, List<Map<String, Object>>> recommendCache,
                         Cache<String, Integer> matchScoreCache) {
        this.jobMapper = jobMapper;
        this.resumeMapper = resumeMapper;
        this.applicationMapper = applicationMapper;
        this.recommendCache = recommendCache;
        this.matchScoreCache = matchScoreCache;
    }

    @PostMapping("/publish")
    public Result<Job> publish(@RequestBody Job job) {
        if (job.getEmployerId() == null) {
            return Result.error("企业ID不能为空");
        }
        job.setStatus(1);
        job.setDeleted(0);
        jobMapper.insert(job);
        return Result.success(job);
    }

    @PostMapping("/draft")
    public Result<Job> saveDraft(@RequestBody Job job) {
        if (job.getEmployerId() == null) {
            return Result.error("企业ID不能为空");
        }
        job.setStatus(2);
        job.setDeleted(0);
        jobMapper.insert(job);
        return Result.success(job);
    }

    @GetMapping("/list")
    public Result<PageResult<Job>> listPublished(
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "100") int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<Job> list = jobMapper.findPublished();
        return Result.success(PageResult.of(list));
    }

    @GetMapping("/search")
    public Result<PageResult<Job>> search(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "experience", required = false) String experience,
            @RequestParam(value = "minSalary", required = false) Integer minSalary,
            @RequestParam(value = "maxSalary", required = false) Integer maxSalary,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "100") int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<Job> list = jobMapper.search(keyword, location, experience, minSalary, maxSalary);
        return Result.success(PageResult.of(list));
    }

    @GetMapping("/list/{employerId}")
    public Result<PageResult<Job>> listByEmployer(
            @PathVariable("employerId") Long employerId,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "100") int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<Job> list = jobMapper.findByEmployerId(employerId);
        return Result.success(PageResult.of(list));
    }

    @GetMapping("/{id}")
    public Result<Job> findById(@PathVariable("id") Long id) {
        Job job = jobMapper.findById(id);
        if (job == null) {
            return Result.error("职位不存在");
        }
        return Result.success(job);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @RequestBody Job job) {
        // 所有权校验
        Job existing = jobMapper.findById(id);
        if (existing == null) {
            return Result.error("职位不存在");
        }
        Long currentUserId = com.zhipin.util.SecurityUtil.getCurrentUserId();
        if (currentUserId == null || !currentUserId.equals(existing.getEmployerId())) {
            return Result.error("无权操作此职位");
        }
        job.setId(id);
        jobMapper.update(job);
        return Result.success();
    }

    @PutMapping("/{id}/take-down")
    public Result<Void> takeDown(@PathVariable("id") Long id) {
        // 所有权校验
        Job existing = jobMapper.findById(id);
        if (existing == null) {
            return Result.error("职位不存在");
        }
        Long currentUserId = com.zhipin.util.SecurityUtil.getCurrentUserId();
        if (currentUserId == null || !currentUserId.equals(existing.getEmployerId())) {
            return Result.error("无权操作此职位");
        }
        jobMapper.takeDown(id);
        return Result.success();
    }

    @PutMapping("/{id}/publish")
    public Result<Void> publishExisting(@PathVariable("id") Long id) {
        Job job = jobMapper.findById(id);
        if (job == null) {
            return Result.error("职位不存在");
        }
        // 所有权校验
        Long currentUserId = com.zhipin.util.SecurityUtil.getCurrentUserId();
        if (currentUserId == null || !currentUserId.equals(job.getEmployerId())) {
            return Result.error("无权操作此职位");
        }
        job.setStatus(1);
        jobMapper.update(job);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        // 所有权校验
        Job existing = jobMapper.findById(id);
        if (existing == null) {
            return Result.error("职位不存在");
        }
        Long currentUserId = com.zhipin.util.SecurityUtil.getCurrentUserId();
        if (currentUserId == null || !currentUserId.equals(existing.getEmployerId())) {
            return Result.error("无权操作此职位");
        }
        jobMapper.softDelete(id);
        return Result.success();
    }

    /**
     * 根据求职者简历推荐职位（计算技能匹配度并按匹配度排序）
     * @param jobseekerId 求职者用户ID
     * @param limit 返回数量（默认 10）
     * @return 带匹配度的职位列表
     */
    @GetMapping("/recommend")
    public Result<List<Map<String, Object>>> recommend(
            @RequestParam("jobseekerId") Long jobseekerId,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {

        // 尝试从缓存获取
        List<Map<String, Object>> cached = recommendCache.getIfPresent(jobseekerId);
        if (cached != null) {
            List<Map<String, Object>> result = limit > 0 && limit < cached.size()
                    ? cached.subList(0, limit) : cached;
            return Result.success(result);
        }

        // 1. 获取求职者简历
        List<Resume> resumes = resumeMapper.findByUserId(jobseekerId);
        String resumeSkills = "";
        if (resumes != null && !resumes.isEmpty()) {
            Resume resume = resumes.get(0);
            resumeSkills = resume.getSkills() == null ? "" : resume.getSkills();
        }

        // 2. 获取所有已发布的职位
        List<Job> jobs = jobMapper.findPublished();
        if (jobs == null || jobs.isEmpty()) {
            return Result.success(Collections.emptyList());
        }

        // 3. 为每个职位计算匹配度，并转换为 Map 输出
        List<Map<String, Object>> result = new ArrayList<>();
        for (Job job : jobs) {
            int score = SkillMatcher.calculateMatchScore(resumeSkills, job.getSkills());

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", job.getId());
            item.put("employerId", job.getEmployerId());
            item.put("title", job.getTitle());
            item.put("description", job.getDescription());
            item.put("skills", job.getSkills());
            item.put("experience", job.getExperience());
            item.put("education", job.getEducation());
            item.put("salaryMin", job.getSalaryMin());
            item.put("salaryMax", job.getSalaryMax());
            item.put("location", job.getLocation());
            item.put("status", job.getStatus());
            item.put("createdAt", job.getCreatedAt());
            item.put("updatedAt", job.getUpdatedAt());
            item.put("companyName", job.getCompanyName());
            item.put("companyScale", job.getCompanyScale());
            item.put("matchScore", score);

            result.add(item);
        }

        // 4. 按匹配度降序排序
        result.sort((a, b) -> {
            int sa = (Integer) a.get("matchScore");
            int sb = (Integer) b.get("matchScore");
            return sb - sa;
        });

        // 5. 写入缓存（存完整列表）
        recommendCache.put(jobseekerId, result);

        if (limit > 0 && limit < result.size()) {
            result = result.subList(0, limit);
        }

        return Result.success(result);
    }

    /**
     * 计算单个职位与求职者简历的匹配度（用于职位详情页展示）
     */
    @GetMapping("/{id}/match-score")
    public Result<Map<String, Object>> getMatchScore(
            @PathVariable("id") Long jobId,
            @RequestParam("jobseekerId") Long jobseekerId) {

        // 尝试从缓存获取
        String cacheKey = jobId + "_" + jobseekerId;
        Integer cachedScore = matchScoreCache.getIfPresent(cacheKey);
        if (cachedScore != null) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("jobId", jobId);
            data.put("matchScore", cachedScore);
            return Result.success(data);
        }

        Job job = jobMapper.findById(jobId);
        if (job == null) {
            return Result.error("职位不存在");
        }

        String resumeSkills = "";
        List<Resume> resumes = resumeMapper.findByUserId(jobseekerId);
        if (resumes != null && !resumes.isEmpty()) {
            resumeSkills = resumes.get(0).getSkills() == null ? "" : resumes.get(0).getSkills();
        }

        int score = SkillMatcher.calculateMatchScore(resumeSkills, job.getSkills());

        // 写入缓存
        matchScoreCache.put(cacheKey, score);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("jobId", jobId);
        data.put("matchScore", score);

        return Result.success(data);
    }

    /**
     * 获取企业每个职位的投递数量
     */
    @GetMapping("/application-count/{employerId}")
    public Result<Map<Long, Long>> getApplicationCountByJob(@PathVariable("employerId") Long employerId) {
        List<Map<String, Object>> countList = applicationMapper.countByEmployerIdGroupByJob(employerId);
        Map<Long, Long> countMap = new HashMap<>();
        for (Map<String, Object> item : countList) {
            Long jobId = ((Number) item.get("jobId")).longValue();
            Long count = ((Number) item.get("count")).longValue();
            countMap.put(jobId, count);
        }
        return Result.success(countMap);
    }
}
