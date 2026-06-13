package com.zhipin.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Jobseeker {

    private Long id;

    private String password;

    private String phone;

    private String email;

    private String avatar;

    private String nickname;

    private String gender;

    private String city;

    private String bio;

    private Integer status;

    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
