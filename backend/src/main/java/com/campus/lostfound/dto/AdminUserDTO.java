package com.campus.lostfound.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台新增用户请求
 */
@Data
public class AdminUserDTO {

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

    @NotNull(message = "请选择角色")
    @Min(value = 0, message = "角色只能是 0 或 1")
    @Max(value = 1, message = "角色只能是 0 或 1")
    private Integer role;
}
