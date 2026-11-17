package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClaimApplyDTO {

    @NotNull(message = "请选择失物")
    private Long lostId;

    @NotNull(message = "请选择拾物")
    private Long foundId;

    /** 操作人（当前登录的失主） */
    @NotNull(message = "用户不能为空")
    private Long operatorId;

    @Size(max = 500, message = "认领说明最多 500 字")
    private String claimDesc;
}
