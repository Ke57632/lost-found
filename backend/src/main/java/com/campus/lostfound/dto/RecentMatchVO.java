package com.campus.lostfound.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 大屏 / 后台：匹配记录展示对象
 */
@Data
public class RecentMatchVO {

    private Long id;

    private Long lostId;
    private String lostTitle;

    private Long foundId;
    private String foundTitle;

    private BigDecimal score;

    private String reason;

    /** 1 = AI 语义匹配，2 = 规则兜底 */
    private Integer matchType;

    /** 0 待确认 / 1 已确认 / 2 已驳回 */
    private Integer status;

    private Integer costMs;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
