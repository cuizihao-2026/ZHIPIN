package com.zhipin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号")
    private String phone;

    @NotBlank(message = "密码不能为空")
    @Pattern(regexp = "^.{6,30}$", message = "密码长度6-30位")
    private String password;

    @NotBlank(message = "短信验证码不能为空")
    private String smsCode;

    @NotBlank(message = "角色不能为空")
    private String role;

    private String companyName;

    private String creditCode;
}
