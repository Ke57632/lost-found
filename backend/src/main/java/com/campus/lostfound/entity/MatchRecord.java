package com.campus.lostfound.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "match_record")
public class MatchRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lost_id", nullable = false)
    private Long lostId;

    @Column(name = "found_id", nullable = false)
    private Long foundId;

    /** 0.00 ~ 1.00 */
    @Column(name = "ai_score", nullable = false)
    private BigDecimal aiScore;

    @Column(name = "ai_reason")
    private String aiReason;

    /** 1 = AI 语义匹配，2 = 规则兜底 */
    @Column(name = "match_type")
    private Integer matchType;

    /** 0 待确认  1 已确认  2 已驳回 */
    private Integer status;

    @Column(name = "cost_ms")
    private Integer costMs;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "create_time", insertable = false, updatable = false)
    private LocalDateTime createTime;
}
