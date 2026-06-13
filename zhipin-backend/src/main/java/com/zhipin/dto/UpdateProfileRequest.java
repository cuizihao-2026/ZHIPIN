package com.zhipin.dto;

import lombok.Data;

@Data
public class UpdateProfileRequest {
    private Long id;
    private String role;
    private String phone;
    private String email;
    private String avatar;

    // 求职者字段
    private String nickname;
    private String gender;
    private String city;
    private String bio;

    // 企业字段
    private String companyName;
    private String creditCode;
    private String industry;
    private String scale;
    private String companyCity;
    private String address;
    private String description;
    private String contactName;
    private String contactPosition;
    private String website;
    private String logo;
}
