package com.zhipin.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Job {

    private Long id;

    private Long employerId;

    private String title;

    private String description;

    private String skills;

    private String experience;

    private String education;

    private Integer salaryMin;

    private Integer salaryMax;

    private String location;

    private Integer status;

    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private String companyName;

    private String companyScale;
}
