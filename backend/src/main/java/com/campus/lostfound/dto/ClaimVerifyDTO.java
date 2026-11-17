package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ClaimVerifyDTO {

    @NotNull(message = "操作人不能为空")
    private Long operatorId;

    /** 线下核销码（演示环境可留空由管理员直接核销） */
    private String code;
}
