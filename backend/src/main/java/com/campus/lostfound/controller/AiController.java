package com.campus.lostfound.controller;

import com.campus.lostfound.common.Result;
import com.campus.lostfound.dto.AiAskDTO;
import com.campus.lostfound.dto.AiAskVO;
import com.campus.lostfound.service.AiAskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AI 找物", description = "首页自然语言找物问答")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiAskService aiAskService;

    @Operation(summary = "自然语言描述物品，AI 返回相似记录")
    @PostMapping("/search")
    public Result<AiAskVO> search(@RequestBody @Valid AiAskDTO dto) {
        return Result.ok(aiAskService.ask(dto));
    }
}
