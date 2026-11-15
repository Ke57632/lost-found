package com.campus.lostfound.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 发布失物 / 拾物的请求参数
 */
@Data
public class ItemPublishDTO {

    @NotNull(message = "用户不能为空")
    private Long userId;

    @NotBlank(message = "请填写标题")
    @Size(max = 100, message = "标题最多 100 个字")
    private String title;

    @NotBlank(message = "请选择类别")
    private String category;

    @Size(max = 1000, message = "描述最多 1000 个字")
    private String description;

    @NotBlank(message = "请填写地点")
    @Size(max = 100, message = "地点最多 100 个字")
    private String location;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime time;

    private String imageUrl;

    @Size(max = 50, message = "联系方式最多 50 个字")
    private String contact;

    /** lost = 失物，found = 拾物 */
    @NotBlank(message = "类型不能为空")
    private String type;
}
