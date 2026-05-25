package com.exam408.exam408auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SendCodeRequest {
    @NotBlank(message = "账号不能为空")
    private String account;
}
