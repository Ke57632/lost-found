package com.campus.lostfound.controller;

import com.campus.lostfound.common.Result;
import com.campus.lostfound.dto.ClaimApplyDTO;
import com.campus.lostfound.dto.ClaimAuditDTO;
import com.campus.lostfound.dto.ClaimVO;
import com.campus.lostfound.dto.ClaimVerifyDTO;
import com.campus.lostfound.service.ClaimService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "认领管理", description = "失主发起认领、拾主/管理员审核、线下核销")
@RestController
@RequestMapping("/api/claim")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimService claimService;

    @Operation(summary = "发起认领申请")
    @PostMapping("/apply")
    public Result<ClaimVO> apply(@RequestBody @Valid ClaimApplyDTO dto) {
        return Result.ok(claimService.apply(dto));
    }

    @Operation(summary = "我的认领（作为失主或拾主）")
    @GetMapping("/my")
    public Result<List<ClaimVO>> my(@RequestParam Long userId) {
        return Result.ok(claimService.listMy(userId));
    }

    @Operation(summary = "审核认领（拾主或管理员）")
    @PutMapping("/{id}/audit")
    public Result<ClaimVO> audit(@PathVariable Long id, @RequestBody @Valid ClaimAuditDTO dto) {
        return Result.ok(claimService.audit(id, dto));
    }

    @Operation(summary = "线下核销（拾主或管理员）")
    @PutMapping("/{id}/verify")
    public Result<ClaimVO> verify(@PathVariable Long id, @RequestBody @Valid ClaimVerifyDTO dto) {
        return Result.ok(claimService.verify(id, dto));
    }

    @Operation(summary = "待处理认领数量（红点）")
    @GetMapping("/active-count")
    public Result<Map<String, Object>> activeCount(@RequestParam Long userId) {
        return Result.ok(Map.of("count", claimService.listMy(userId).stream()
                .filter(c -> c.getStatus() != null && c.getStatus() <= 1)
                .count()));
    }
}
