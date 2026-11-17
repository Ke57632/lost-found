package com.campus.lostfound.controller;

import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.entity.Notification;
import com.campus.lostfound.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "站内消息", description = "匹配提醒、认领状态变更、核销完成通知")
@RestController
@RequestMapping("/api/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "我的消息（分页）")
    @GetMapping
    public Result<PageResult<Notification>> page(@RequestParam Long userId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return Result.ok(PageResult.of(notificationService.page(userId, page, size)));
    }

    @Operation(summary = "未读消息数")
    @GetMapping("/unread")
    public Result<Map<String, Long>> unread(@RequestParam Long userId) {
        return Result.ok(Map.of("count", notificationService.unreadCount(userId)));
    }

    @Operation(summary = "标记单条已读")
    @PutMapping("/{id}/read")
    public Result<Void> read(@PathVariable Long id, @RequestParam Long userId) {
        notificationService.markRead(id, userId);
        return Result.ok();
    }

    @Operation(summary = "全部标记已读")
    @PutMapping("/read-all")
    public Result<Map<String, Integer>> readAll(@RequestParam Long userId) {
        return Result.ok(Map.of("count", notificationService.markAllRead(userId)));
    }
}
