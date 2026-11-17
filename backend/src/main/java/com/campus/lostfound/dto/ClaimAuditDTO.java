package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClaimAuditDTO {

    @NotNull(message = "操作人不能为空")
    private Long operatorId;

    @NotNull(message = "请选择通过或驳回")
    private Boolean approved;

    @Size(max = 255, message = "审核意见最多 255 字")
    private String remark;
}
