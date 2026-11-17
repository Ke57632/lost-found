package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 账号密码登录请求
 */
@Data
public class LoginDTO {

    @NotBlank(message = "请填写账号")
    private String username;

    @NotBlank(message = "请填写密码")
    private String password;
}
