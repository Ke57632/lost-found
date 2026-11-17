package com.campus.lostfound.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 认领记录展示对象：聚合失物 / 拾物标题与双方昵称，前端无需二次查询。
 */
@Data
public class ClaimVO {

    private Long id;
    private Long lostId;
    private Long foundId;
    private String lostTitle;
    private String foundTitle;
    private String category;
    private String location;
    private String imageUrl;

    private Long claimantId;
    private String claimantName;
    private Long keeperId;
    private String keeperName;

    private String claimDesc;
    private Integer status;
    private String auditRemark;

    /** 仅认领人与管理员可见 */
    private String verifyCode;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime auditTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime completeTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
