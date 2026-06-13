package com.zhipin.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Resume {

    private Long id;

    private Long userId;

    private String originalFilename;

    private String fileUrl;

    private Long fileSize;

    private String content;

    private String name;

    private String email;

    private String phone;

    private String experience;

    private String summary;

    private String skills;

    private String status;

    private LocalDateTime createdAt;
}
