package com.campus.lostfound.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 认领申请：失主对某条拾物发起认领，拾主或管理员审核，线下核销后闭环。
 */
@Data
@Entity
@Table(name = "claim_record")
public class ClaimRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lost_id", nullable = false)
    private Long lostId;

    @Column(name = "found_id", nullable = false)
    private Long foundId;

    /** 认领人（失物发布者） */
    @Column(name = "claimant_id", nullable = false)
    private Long claimantId;

    /** 拾主（拾物发布者） */
    @Column(name = "keeper_id", nullable = false)
    private Long keeperId;

    @Column(name = "claim_desc")
    private String claimDesc;

    /** 0 待审核  1 已通过  2 已驳回  3 已核销 */
    private Integer status;

    @Column(name = "audit_remark")
    private String auditRemark;

    /** 线下核销码，审核通过后由认领人出示给拾主 */
    @Column(name = "verify_code")
    private String verifyCode;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "audit_time")
    private LocalDateTime auditTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "complete_time")
    private LocalDateTime completeTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "create_time", insertable = false, updatable = false)
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "update_time", insertable = false, updatable = false)
    private LocalDateTime updateTime;
}
