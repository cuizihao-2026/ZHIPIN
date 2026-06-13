package com.zhipin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class SendSmsRequest {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /** register / login / reset */
    @NotBlank(message = "用途不能为空")
    private String purpose;

    /**
     * 阿里云验证码2.0 滑块验证凭证
     * 前端用户完成滑块验证后，从阿里云 JS SDK 获取的 captchaVerifyParam
     * 生产环境必传，开发环境可省略
     */
    private String captchaVerifyParam;
}
