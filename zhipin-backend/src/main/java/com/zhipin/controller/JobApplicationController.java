package com.zhipin.controller;

import com.github.pagehelper.PageHelper;
import com.zhipin.common.PageResult;
import com.zhipin.common.Result;
import com.zhipin.entity.ApplicationRecord;
import com.zhipin.entity.Employer;
import com.zhipin.entity.Job;
import com.zhipin.entity.JobApplication;
import com.zhipin.mapper.ApplicationRecordMapper;
import com.zhipin.mapper.EmployerMapper;
import com.zhipin.mapper.JobApplicationMapper;
import com.zhipin.mapper.JobMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/application")
public class JobApplicationController {

    private final JobApplicationMapper applicationMapper;
    private final JobMapper jobMapper;
    private final ApplicationRecordMapper applicationRecordMapper;
    private final EmployerMapper employerMapper;

    public JobApplicationController(JobApplicationMapper applicationMapper, JobMapper jobMapper,
                                    ApplicationRecordMapper applicationRecordMapper,
                                    EmployerMapper employerMapper) {
        this.applicationMapper = applicationMapper;
        this.jobMapper = jobMapper;
        this.applicationRecordMapper = applicationRecordMapper;
        this.employerMapper = employerMapper;
    }

    @PostMapping("/apply")
    @org.springframework.transaction.annotation.Transactional
    public Result<JobApplication> apply(@RequestBody JobApplication application) {
        if (application.getJobseekerId() == null || application.getJobId() == null) {
            return Result.error("求职者ID和职位ID不能为空");
        }
        JobApplication existing = applicationMapper.findByJobseekerAndJob(
                application.getJobseekerId(), application.getJobId());
        if (existing != null) {
            return Result.error(409, "您已投递过该职位");
        }
        Job job = jobMapper.findById(application.getJobId());
        if (job == null) {
            return Result.error("职位不存在");
        }
        if (job.getStatus() == null || job.getStatus() != 1) {
            return Result.error("职位已下架");
        }
        application.setEmployerId(job.getEmployerId());
        application.setStatus(1);
        try {
            applicationMapper.insert(application);
        } catch (DuplicateKeyException e) {
            return Result.error(409, "您已投递过该职位");
        }

        // 同步写入申请记录表（在同一事务中）
        ApplicationRecord record = new ApplicationRecord();
        record.setJobseekerId(application.getJobseekerId());
        record.setJobId(application.getJobId());
        record.setEmployerId(application.getEmployerId());
        applicationRecordMapper.insert(record);

        return Result.success(application);
    }

    @GetMapping("/check/{jobseekerId}/{jobId}")
    public Result<Boolean> checkApplied(@PathVariable("jobseekerId") Long jobseekerId,
                                         @PathVariable("jobId") Long jobId) {
        JobApplication existing = applicationMapper.findByJobseekerAndJob(jobseekerId, jobId);
        return Result.success(existing != null);
    }

    @GetMapping("/jobseeker/{jobseekerId}")
    public Result<PageResult<JobApplication>> listByJobseeker(
            @PathVariable("jobseekerId") Long jobseekerId,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<JobApplication> list = applicationMapper.findByJobseekerId(jobseekerId);
        return Result.success(PageResult.of(list));
    }

    @GetMapping("/employer/{employerId}")
    public Result<PageResult<JobApplication>> listByEmployer(
            @PathVariable("employerId") Long employerId,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<JobApplication> list = applicationMapper.findByEmployerId(employerId);
        return Result.success(PageResult.of(list));
    }

    @GetMapping("/job/{jobId}")
    public Result<PageResult<JobApplication>> listByJob(
            @PathVariable("jobId") Long jobId,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<JobApplication> list = applicationMapper.findByJobId(jobId);
        return Result.success(PageResult.of(list));
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable("id") Long id,
                                      @RequestParam("status") Integer status) {
        if (status == null || status < 1 || status > 6) {
            return Result.error("无效的状态值");
        }
        applicationMapper.updateStatus(id, status);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable("id") Long id,
                                @RequestBody JobApplication application) {
        application.setId(id);
        applicationMapper.update(application);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        applicationMapper.softDelete(id);
        return Result.success();
    }

    @GetMapping("/{id}/employer-contact")
    public Result<Map<String, Object>> getEmployerContact(@PathVariable("id") Long id) {
        JobApplication app = applicationMapper.findById(id);
        if (app == null) {
            return Result.error("申请记录不存在");
        }
        // 只有面试邀请状态才能查看联系方式
        if (app.getStatus() == null || app.getStatus() < 3) {
            return Result.error("暂未开放联系方式，请等待面试邀请");
        }
        Employer employer = employerMapper.findById(app.getEmployerId());
        if (employer == null) {
            return Result.error("企业信息不存在");
        }
        Map<String, Object> contact = new HashMap<>();
        contact.put("companyName", employer.getCompanyName());
        contact.put("contactName", employer.getContactName());
        contact.put("phone", employer.getPhone());
        contact.put("email", employer.getEmail());
        contact.put("address", employer.getAddress());
        contact.put("industry", employer.getIndustry());
        contact.put("scale", employer.getScale());
        return Result.success(contact);
    }

    @GetMapping("/stats/employer/{employerId}")
    public Result<Map<String, Object>> getEmployerStats(@PathVariable("employerId") Long employerId) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", applicationMapper.countByEmployerId(employerId));
        stats.put("pending", applicationMapper.countByEmployerIdAndStatus(employerId, 1));
        stats.put("viewed", applicationMapper.countByEmployerIdAndStatus(employerId, 2));
        stats.put("interview", applicationMapper.countByEmployerIdAndStatus(employerId, 3));
        stats.put("rejected", applicationMapper.countByEmployerIdAndStatus(employerId, 4));
        stats.put("hired", applicationMapper.countByEmployerIdAndStatus(employerId, 5));
        stats.put("cancelled", applicationMapper.countByEmployerIdAndStatus(employerId, 6));
        return Result.success(stats);
    }

    @GetMapping("/stats/jobseeker/{jobseekerId}")
    public Result<Long> getJobseekerCount(@PathVariable("jobseekerId") Long jobseekerId) {
        return Result.success(applicationMapper.countByJobseekerId(jobseekerId));
    }

    @GetMapping("/calendar/{employerId}")
    public Result<List<JobApplication>> getInterviewCalendar(@PathVariable("employerId") Long employerId) {
        List<JobApplication> interviews = applicationMapper.findInterviewCalendar(employerId);
        return Result.success(interviews);
    }
}
