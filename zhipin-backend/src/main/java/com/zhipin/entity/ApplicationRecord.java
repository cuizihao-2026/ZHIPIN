package com.zhipin.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ApplicationRecord {

    private Long id;

    private Long jobseekerId;

    private Long jobId;

    private Long employerId;

    private LocalDateTime createdAt;
}
