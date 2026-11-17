package com.campus.lostfound.dto;

import lombok.Data;

import java.util.List;

/**
 * 首页 AI 问答结果
 */
@Data
public class AiAskVO {

    /** AI 的自然语言回复 */
    private String reply;

    /** ai：大模型回答；rule：本地关键词兜底 */
    private String source;

    private List<AiAskItemVO> items;
}
