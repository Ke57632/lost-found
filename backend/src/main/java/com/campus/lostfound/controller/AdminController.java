package com.campus.lostfound.controller;

import com.campus.lostfound.common.PageResult;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.dto.AdminUserDTO;
import com.campus.lostfound.dto.ClaimAuditDTO;
import com.campus.lostfound.dto.ClaimVO;
import com.campus.lostfound.dto.ClaimVerifyDTO;
import com.campus.lostfound.dto.RecentMatchVO;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.service.AdminService;
import com.campus.lostfound.service.ClaimService;
import com.campus.lostfound.service.TokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "后台管理", description = "失物 / 拾物 / 匹配记录 / 用户管理")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final ClaimService claimService;
    private final TokenService tokenService;

    @Operation(summary = "失物分页（后台）")
    @GetMapping("/lost")
    public Result<PageResult<ItemLost>> pageLost(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) Integer status,
                                                 @RequestParam(required = false) String category,
                                                 @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.pageLost(page, size, status, category, keyword));
    }

    @Operation(summary = "拾物分页（后台）")
    @GetMapping("/found")
    public Result<PageResult<ItemFound>> pageFound(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) String category,
                                                   @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.pageFound(page, size, status, category, keyword));
    }

    @Operation(summary = "删除失物")
    @DeleteMapping("/lost/{id}")
    public Result<Void> deleteLost(@PathVariable Long id) {
        adminService.deleteLost(id);
        return Result.ok();
    }

    @Operation(summary = "删除拾物")
    @DeleteMapping("/found/{id}")
    public Result<Void> deleteFound(@PathVariable Long id) {
        adminService.deleteFound(id);
        return Result.ok();
    }

    @Operation(summary = "匹配记录分页")
    @GetMapping("/match")
    public Result<PageResult<RecentMatchVO>> pageMatch(@RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "10") int size,
                                                       @RequestParam(required = false) Integer status) {
        return Result.ok(adminService.pageMatch(page, size, status));
    }

    @Operation(summary = "确认 / 驳回匹配")
    @PutMapping("/match/{id}/status")
    public Result<Void> updateMatchStatus(@PathVariable Long id,
                                          @RequestBody Map<String, Integer> body) {
        adminService.updateMatchStatus(id, body.get("status"));
        return Result.ok();
    }

    @Operation(summary = "用户分页")
    @GetMapping("/user")
    public Result<PageResult<User>> pageUser(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.pageUser(page, size, keyword));
    }

    @Operation(summary = "新增用户")
    @PostMapping("/user")
    public Result<User> createUser(@RequestBody @Valid AdminUserDTO dto) {
        return Result.ok(adminService.createUser(dto));
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/user/{id}")
    public Result<Void> deleteUser(@PathVariable Long id,
                                   @RequestHeader(value = "Authorization", required = false) String authorization) {
        adminService.deleteUser(id, tokenService.resolve(extractToken(authorization)));
        return Result.ok();
    }

    private String extractToken(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return null;
        }
        String token = authorization.trim();
        return token.startsWith("Bearer ") ? token.substring(7).trim() : token;
    }

    // ==================== 认领审批 ====================

    @Operation(summary = "认领记录分页（后台）")
    @GetMapping("/claim")
    public Result<PageResult<ClaimVO>> pageClaim(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) Integer status) {
        return Result.ok(claimService.pageForAdmin(page, size, status));
    }

    @Operation(summary = "管理员审核认领")
    @PutMapping("/claim/{id}/audit")
    public Result<ClaimVO> auditClaim(@PathVariable Long id,
                                      @RequestBody @Valid ClaimAuditDTO dto) {
        return Result.ok(claimService.audit(id, dto));
    }

    @Operation(summary = "管理员核销认领")
    @PutMapping("/claim/{id}/verify")
    public Result<ClaimVO> verifyClaim(@PathVariable Long id,
                                       @RequestBody @Valid ClaimVerifyDTO dto) {
        return Result.ok(claimService.verify(id, dto));
    }
}
