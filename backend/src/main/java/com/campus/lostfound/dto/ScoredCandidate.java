package com.campus.lostfound.dto;

/**
 * 匹配打分结果（内部使用）：候选记录 id + 置信度 + 理由
 */
public record ScoredCandidate(Long candidateId, double score, String reason) {
}
