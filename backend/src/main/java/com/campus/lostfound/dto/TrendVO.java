package com.campus.lostfound.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 近 N 天趋势
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendVO {

    /** 形如 11-08 */
    private String date;

    private long lost;

    private long found;
}
