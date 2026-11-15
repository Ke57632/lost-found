package com.campus.lostfound.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "item_lost")
public class ItemLost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    private String title;

    /** 证件 / 电子产品 / 书籍 / 衣物 / 钥匙 / 运动器材 / 其他 */
    private String category;

    private String description;
    private String location;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "lost_time")
    private LocalDateTime lostTime;

    @Column(name = "image_url")
    private String imageUrl;

    private String contact;

    /** 0 待找回  1 已匹配  2 已找回  3 已关闭 */
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "create_time", insertable = false, updatable = false)
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "update_time", insertable = false, updatable = false)
    private LocalDateTime updateTime;
}
