package com.campus.lostfound.controller;

import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.dto.ItemPublishDTO;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.service.ItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "物品管理", description = "失物 / 拾物的发布、查询、状态更新")
@RestController
@RequestMapping("/api/item")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    // ==================== 发布 ====================

    @Operation(summary = "发布失物")
    @PostMapping("/lost")
    public Result<Long> publishLost(@RequestBody @Valid ItemPublishDTO dto) {
        requireType(dto, "lost");
        return Result.ok(itemService.publishLost(dto));
    }

    @Operation(summary = "发布拾物")
    @PostMapping("/found")
    public Result<Long> publishFound(@RequestBody @Valid ItemPublishDTO dto) {
        requireType(dto, "found");
        return Result.ok(itemService.publishFound(dto));
    }

    // ==================== 列表 ====================

    @Operation(summary = "失物分页列表（支持类别、关键词筛选）")
    @GetMapping("/lost")
    public Result<PageResult<ItemLost>> pageLost(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) String category,
                                                 @RequestParam(required = false) String keyword) {
        return Result.ok(PageResult.of(itemService.pageLost(page, size, category, keyword)));
    }

    @Operation(summary = "拾物分页列表（支持类别、关键词筛选）")
    @GetMapping("/found")
    public Result<PageResult<ItemFound>> pageFound(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String category,
                                                   @RequestParam(required = false) String keyword) {
        return Result.ok(PageResult.of(itemService.pageFound(page, size, category, keyword)));
    }

    // ==================== 详情 ====================

    @Operation(summary = "失物详情")
    @GetMapping("/lost/{id}")
    public Result<ItemLost> getLost(@PathVariable Long id) {
        return Result.ok(itemService.getLost(id));
    }

    @Operation(summary = "拾物详情")
    @GetMapping("/found/{id}")
    public Result<ItemFound> getFound(@PathVariable Long id) {
        return Result.ok(itemService.getFound(id));
    }

    // ==================== 我的发布 ====================

    @Operation(summary = "我发布的失物")
    @GetMapping("/my/lost")
    public Result<List<ItemLost>> myLost(@RequestParam Long userId) {
        return Result.ok(itemService.listMyLost(userId));
    }

    @Operation(summary = "我发布的拾物")
    @GetMapping("/my/found")
    public Result<List<ItemFound>> myFound(@RequestParam Long userId) {
        return Result.ok(itemService.listMyFound(userId));
    }

    // ==================== 状态 ====================

    @Operation(summary = "更新失物状态")
    @PutMapping("/lost/{id}/status")
    public Result<Void> updateLostStatus(@PathVariable Long id,
                                         @RequestBody Map<String, Integer> body) {
        itemService.updateLostStatus(id, body.get("status"));
        return Result.ok();
    }

    @Operation(summary = "更新拾物状态")
    @PutMapping("/found/{id}/status")
    public Result<Void> updateFoundStatus(@PathVariable Long id,
                                          @RequestBody Map<String, Integer> body) {
        itemService.updateFoundStatus(id, body.get("status"));
        return Result.ok();
    }

    // ==================== 私有方法 ====================

    private void requireType(ItemPublishDTO dto, String expected) {
        if (!expected.equals(dto.getType())) {
            throw new BusinessException("类型不匹配，应该传 type=" + expected);
        }
    }
}
