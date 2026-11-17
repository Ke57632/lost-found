package com.campus.lostfound.dto;

import lombok.Data;

/**
 * AI 问答命中的单条物品
 */
@Data
public class AiAskItemVO {

    private Long id;

    /** lost / found */
    private String type;

    private String title;
    private String category;
    private String description;
    private String location;
    private String time;
    private String imageUrl;
    private Integer status;

    /** 0~1 的相似度 */
    private Double score;

    /** 命中理由 */
    private String reason;
}
