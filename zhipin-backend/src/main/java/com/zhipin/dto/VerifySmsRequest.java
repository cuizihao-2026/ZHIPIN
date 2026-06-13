package com.zhipin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifySmsRequest {

    @NotBlank(message = "手机号不能为空")
    private String phone;

    @NotBlank(message = "用途不能为空")
    private String purpose;

    @NotBlank(message = "验证码不能为空")
    private String code;
}
