package com.zhipin.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Employer {

    private Long id;

    private String password;

    private String phone;

    private String email;

    private String avatar;

    private String companyName;

    private String creditCode;

    private String industry;

    private String scale;

    private String city;

    private String address;

    private String description;

    private String contactName;

    private String contactPosition;

    private String website;

    private String logo;

    private Integer status;

    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
