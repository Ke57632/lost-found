package com.campus.lostfound.service;

/**
 * 失物 - 拾物智能匹配服务（阶段四）
 */
public interface MatchService {

    /**
     * 为指定失物匹配拾物候选，写入 match_record
     *
     * @return 新增匹配记录条数
     */
    int matchForLost(Long lostId);

    /**
     * 为指定拾物匹配失物候选，写入 match_record
     */
    int matchForFound(Long foundId);

    /** 异步版本：发布失物后触发，不阻塞用户请求 */
    void matchForLostAsync(Long lostId);

    /** 异步版本：发布拾物后触发 */
    void matchForFoundAsync(Long foundId);

    /** 全量扫描待处理失物并重新匹配（演示 / 答辩手动触发） */
    int scanAll();

    /** 异步全量扫描 */
    void scanAllAsync();
}
