package com.campus.lostfound.dto;

/**
 * AI 问答命中的候选（内部使用）：类型 + 记录 id + 置信度 + 理由
 */
public record AiPick(String type, Long id, double score, String reason) {
}
