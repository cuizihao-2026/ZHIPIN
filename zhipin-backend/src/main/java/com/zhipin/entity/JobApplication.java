package com.zhipin.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class JobApplication {

    private Long id;

    private Long jobseekerId;

    private Long jobId;

    private Long employerId;

    private Long resumeId;

    private Integer status;

    private String employerNote;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime interviewTime;

    private Integer deleted;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    private String jobTitle;

    private String jobLocation;

    private Integer jobSalaryMin;

    private Integer jobSalaryMax;

    private String companyName;

    private String companyScale;

    private String jobseekerName;

    private String jobseekerPhone;

    private String jobseekerAvatar;

    private String resumeOriginalFilename;

    private String resumeFileUrl;

    private String resumeContent;

    private String resumeSkills;

    private String resumeExperience;

    private String applicantName;

    private String email;
}
