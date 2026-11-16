package com.campus.lostfound.controller;

import com.campus.lostfound.common.Result;
import com.campus.lostfound.entity.MatchRecord;
import com.campus.lostfound.repository.MatchRecordRepository;
import com.campus.lostfound.service.MatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "智能匹配", description = "DeepSeek 语义匹配 + 规则兜底，异步执行")
@RestController
@RequestMapping("/api/match")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;
    private final MatchRecordRepository matchRepo;

    @Operation(summary = "触发某条失物的智能匹配（异步）")
    @PostMapping("/lost/{id}")
    public Result<String> matchLost(@PathVariable Long id) {
        matchService.matchForLostAsync(id);
        return Result.ok("已提交匹配任务");
    }

    @Operation(summary = "触发某条拾物的智能匹配（异步）")
    @PostMapping("/found/{id}")
    public Result<String> matchFound(@PathVariable Long id) {
        matchService.matchForFoundAsync(id);
        return Result.ok("已提交匹配任务");
    }

    @Operation(summary = "全量扫描待处理失物并重新匹配（异步，演示用）")
    @PostMapping("/scan")
    public Result<String> scan() {
        matchService.scanAllAsync();
        return Result.ok("已开始全量扫描匹配");
    }

    @Operation(summary = "查看某条失物的匹配记录")
    @GetMapping("/lost/{id}")
    public Result<List<MatchRecord>> listByLost(@PathVariable Long id) {
        return Result.ok(matchRepo.findByLostIdOrderByAiScoreDesc(id));
    }

    @Operation(summary = "查看某条拾物的匹配记录")
    @GetMapping("/found/{id}")
    public Result<List<MatchRecord>> listByFound(@PathVariable Long id) {
        return Result.ok(matchRepo.findByFoundIdOrderByAiScoreDesc(id));
    }
}
