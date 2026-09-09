package com.campus.workstudy.modules.auth.controller;

import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.auth.dto.ChangePasswordRequest;
import com.campus.workstudy.modules.auth.dto.LoginRequest;
import com.campus.workstudy.modules.auth.dto.RegisterRequest;
import com.campus.workstudy.modules.auth.dto.TokenResponse;
import com.campus.workstudy.modules.auth.dto.UserProfileVO;
import com.campus.workstudy.modules.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "认证")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "注册（学生/单位）")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.ok();
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "刷新令牌")
    @PostMapping("/refresh")
    public Result<TokenResponse> refresh(@RequestBody Map<String, String> body) {
        return Result.ok(authService.refresh(body.get("refreshToken")));
    }

    @Operation(summary = "个人资料")
    @GetMapping("/profile")
    public Result<UserProfileVO> profile() {
        return Result.ok(authService.getProfile(UserContext.userId()));
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(UserContext.userId(), request);
        return Result.ok();
    }

    @Operation(summary = "权限点列表")
    @GetMapping("/permissions")
    public Result<List<String>> permissions() {
        return Result.ok(authService.getPermissions(UserContext.userId()));
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout(UserContext.userId());
        return Result.ok();
    }
}
