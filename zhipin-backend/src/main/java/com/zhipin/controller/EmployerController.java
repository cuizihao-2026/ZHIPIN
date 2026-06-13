package com.zhipin.controller;

import com.zhipin.common.Result;
import com.zhipin.entity.Employer;
import com.zhipin.mapper.EmployerMapper;
import com.zhipin.mapper.ApplicationRecordMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employer")
public class EmployerController {

    private final EmployerMapper employerMapper;
    private final ApplicationRecordMapper applicationRecordMapper;

    public EmployerController(EmployerMapper employerMapper, ApplicationRecordMapper applicationRecordMapper) {
        this.employerMapper = employerMapper;
        this.applicationRecordMapper = applicationRecordMapper;
    }

    @GetMapping("/{id}")
    public Result<Employer> getById(@PathVariable("id") Long id) {
        Employer employer = employerMapper.findById(id);
        if (employer == null) {
            return Result.error("企业不存在");
        }
        employer.setPassword(null);
        return Result.success(employer);
    }

    @GetMapping("/{id}/application-trend")
    public Result<List<Map<String, Object>>> applicationTrend(@PathVariable("id") Long id) {
        List<Map<String, Object>> data = applicationRecordMapper.countDailyByEmployerId(id);
        return Result.success(data);
    }
}
