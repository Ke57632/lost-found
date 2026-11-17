package com.campus.lostfound.dto;

import lombok.Data;

/**
 * 大屏顶部概览数据
 */
@Data
public class OverviewVO {

    /** 失物总数 */
    private long totalLost;

    /** 拾物总数 */
    private long totalFound;

    /** AI 匹配记录数 */
    private long matchCount;

    /** 匹配成功率（百分比，保留 1 位小数） */
    private double successRate;

    /** 今日新增（失物 + 拾物） */
    private long todayNew;

    /** 待处理失物 */
    private long pendingLost;

    /** 待认领拾物 */
    private long pendingFound;

    /** 平均找回时长（小时，已核销认领的均值） */
    private double avgRecoveryHours;
}
