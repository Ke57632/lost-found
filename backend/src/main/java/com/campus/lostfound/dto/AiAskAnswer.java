package com.campus.lostfound.dto;

import java.util.List;

/**
 * 大模型问答结果（内部使用）
 */
public record AiAskAnswer(String reply, List<AiPick> picks) {
}
