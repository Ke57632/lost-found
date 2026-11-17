package com.campus.lostfound.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "sys_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 登录账号（管理员 / 学生通用） */
    @Column(unique = true)
    private String username;

    /** PBKDF2 密码哈希，不返回给前端 */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    /** 微信 openid 或演示账号标识 */
    @Column(unique = true)
    private String openid;

    /** 0 学生  1 管理员 */
    private Integer role;

    private String nickname;
    private String avatar;
    private String phone;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "create_time", insertable = false, updatable = false)
    private LocalDateTime createTime;
}
