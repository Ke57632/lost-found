package com.campus.lostfound.controller;

import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Random;

@Tag(name = "用户", description = "演示账号登录（不依赖微信）")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepo;
    private final Random random = new Random();

    /**
     * 演示登录：前端生成一个 openid 并持久化，首次登录自动建号。
     * 真实环境应改为 wx.login -> code2session 换 openid。
     */
    @Operation(summary = "演示账号登录")
    @PostMapping("/login")
    public Result<User> login(@RequestBody Map<String, String> body) {
        String openid = body.get("openid");
        if (openid == null || openid.isBlank()) {
            throw new BusinessException("openid 不能为空");
        }
        User user = userRepo.findByOpenid(openid)
                .orElseGet(() -> {
                    User u = new User();
                    u.setOpenid(openid);
                    u.setNickname("同学" + (1000 + random.nextInt(9000)));
                    u.setRole(0);
                    return userRepo.save(u);
                });
        return Result.ok(user);
    }

    @Operation(summary = "用户信息")
    @GetMapping("/{id}")
    public Result<User> detail(@PathVariable Long id) {
        return Result.ok(userRepo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "用户不存在")));
    }

    @Operation(summary = "修改昵称")
    @PutMapping("/{id}/nickname")
    public Result<User> updateNickname(@PathVariable Long id,
                                       @RequestBody Map<String, String> body) {
        String nickname = body.get("nickname");
        if (nickname == null || nickname.isBlank()) {
            throw new BusinessException("昵称不能为空");
        }
        User user = userRepo.findById(id)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        user.setNickname(nickname.trim());
        return Result.ok(userRepo.save(user));
    }
}
