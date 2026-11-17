package com.campus.lostfound.controller;

import com.campus.lostfound.common.BusinessException;
import com.campus.lostfound.common.Result;
import com.campus.lostfound.dto.LoginDTO;
import com.campus.lostfound.dto.LoginVO;
import com.campus.lostfound.dto.RegisterDTO;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.repository.UserRepository;
import com.campus.lostfound.service.TokenService;
import com.campus.lostfound.utils.PasswordUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "用户", description = "注册 / 登录 / 个人信息")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepo;
    private final TokenService tokenService;

    @Operation(summary = "注册（学生账号）")
    @PostMapping("/register")
    public Result<User> register(@RequestBody @Valid RegisterDTO dto) {
        String username = dto.getUsername().trim();
        if (userRepo.existsByUsername(username)) {
            throw new BusinessException("账号已被注册，请换一个");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(PasswordUtils.encode(dto.getPassword()));
        user.setNickname(dto.getNickname().trim());
        user.setPhone(dto.getPhone());
        user.setRole(0);
        return Result.ok(userRepo.save(user));
    }

    @Operation(summary = "账号密码登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginDTO dto) {
        User user = userRepo.findByUsername(dto.getUsername().trim())
                .orElseThrow(() -> new BusinessException("账号或密码错误"));
        if (!PasswordUtils.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }
        return Result.ok(new LoginVO(tokenService.issue(user.getId()), user));
    }

    @Operation(summary = "当前登录用户")
    @GetMapping("/me")
    public Result<User> me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        User user = userRepo.findById(requireUserId(authorization))
                .orElseThrow(() -> new BusinessException(401, "登录已过期，请重新登录"));
        return Result.ok(user);
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        tokenService.revoke(extractToken(authorization));
        return Result.ok();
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

    private Long requireUserId(String authorization) {
        Long userId = tokenService.resolve(extractToken(authorization));
        if (userId == null) {
            throw new BusinessException(401, "登录已过期，请重新登录");
        }
        return userId;
    }

    private String extractToken(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return null;
        }
        String token = authorization.trim();
        return token.startsWith("Bearer ") ? token.substring(7).trim() : token;
    }
}
