package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学生注册请求
 */
@Data
public class RegisterDTO {

    @NotBlank(message = "请填写账号")
    @Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$", message = "账号为 3~20 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "请填写密码")
    @Size(min = 6, max = 32, message = "密码长度 6~32 位")
    private String password;

    @NotBlank(message = "请填写昵称")
    @Size(max = 20, message = "昵称最多 20 个字")
    private String nickname;

    @Size(max = 20, message = "手机号最多 20 位")
    private String phone;
}
