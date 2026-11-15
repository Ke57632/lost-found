package com.campus.lostfound.controller;

import com.campus.lostfound.common.Result;
import com.campus.lostfound.dto.NameValueVO;
import com.campus.lostfound.dto.OverviewVO;
import com.campus.lostfound.dto.RecentMatchVO;
import com.campus.lostfound.dto.TrendVO;
import com.campus.lostfound.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "数据大屏", description = "概览、趋势、类别、区域、最近匹配")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "顶部概览")
    @GetMapping("/overview")
    public Result<OverviewVO> overview() {
        return Result.ok(dashboardService.overview());
    }

    @Operation(summary = "近 N 天发布趋势")
    @GetMapping("/trend")
    public Result<List<TrendVO>> trend(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(dashboardService.trend(days));
    }

    @Operation(summary = "类别分布")
    @GetMapping("/category")
    public Result<List<NameValueVO>> category() {
        return Result.ok(dashboardService.category());
    }

    @Operation(summary = "区域分布 Top N")
    @GetMapping("/location")
    public Result<List<NameValueVO>> location(@RequestParam(defaultValue = "5") int limit) {
        return Result.ok(dashboardService.location(limit));
    }

    @Operation(summary = "最近匹配记录")
    @GetMapping("/recent")
    public Result<List<RecentMatchVO>> recent(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(dashboardService.recent(limit));
    }
}
