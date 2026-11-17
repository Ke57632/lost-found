package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 首页 AI 问答请求：用自然语言描述丢失 / 捡到的物品
 */
@Data
public class AiAskDTO {

    @NotBlank(message = "请输入要查找的物品描述")
    @Size(max = 300, message = "描述最多 300 字")
    private String query;
}
