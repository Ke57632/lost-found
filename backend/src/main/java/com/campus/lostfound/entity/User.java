package com.campus.lostfound.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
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
