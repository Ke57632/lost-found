package com.campus.lostfound.dto;

import com.campus.lostfound.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录返回：令牌 + 用户信息
 */
@Data
@AllArgsConstructor
public class LoginVO {

    private String token;

    private User user;
}
