package com.campus.workstudy.modules.auth.controller;

import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.common.result.Result;
import com.campus.workstudy.modules.auth.dto.ChangePasswordRequest;
import com.campus.workstudy.modules.auth.dto.LoginRequest;
import com.campus.workstudy.modules.auth.dto.RegisterRequest;
import com.campus.workstudy.modules.auth.dto.ProfileUpdateRequest;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.auth.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.util.StringUtils;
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
    private final UserMapper userMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;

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

    @Operation(summary = "修改个人资料")
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody ProfileUpdateRequest request) {
        Long userId = UserContext.userId();
        String type = UserContext.userType();
        var uw = new LambdaUpdateWrapper<com.campus.workstudy.modules.auth.entity.User>().eq(com.campus.workstudy.modules.auth.entity.User::getId, userId);
        boolean changed = false;
        if (StringUtils.hasText(request.getNickname())) { uw.set(com.campus.workstudy.modules.auth.entity.User::getNickname, request.getNickname()); changed = true; }
        if (StringUtils.hasText(request.getPhone())) { uw.set(com.campus.workstudy.modules.auth.entity.User::getPhone, request.getPhone()); changed = true; }
        if (StringUtils.hasText(request.getEmail())) { uw.set(com.campus.workstudy.modules.auth.entity.User::getEmail, request.getEmail()); changed = true; }
        if (changed) { userMapper.update(null, uw); }
        if ("STUDENT".equals(type)) {
            StudentProfile sp = studentProfileMapper.selectOne(Wrappers.<StudentProfile>lambdaQuery().eq(StudentProfile::getUserId, userId).last("LIMIT 1"));
            if (sp != null) {
                var sw = new LambdaUpdateWrapper<StudentProfile>().eq(StudentProfile::getId, sp.getId());
                if (StringUtils.hasText(request.getName())) sw.set(StudentProfile::getName, request.getName());
                if (StringUtils.hasText(request.getPhone())) sw.set(StudentProfile::getPhone, request.getPhone());
                if (StringUtils.hasText(request.getCollege())) sw.set(StudentProfile::getCollege, request.getCollege());
                if (StringUtils.hasText(request.getMajor())) sw.set(StudentProfile::getMajor, request.getMajor());
                if (StringUtils.hasText(request.getFreeTime())) sw.set(StudentProfile::getFreeTime, request.getFreeTime());
                if (StringUtils.hasText(request.getHobbies())) sw.set(StudentProfile::getHobbies, request.getHobbies());
                studentProfileMapper.update(null, sw);
            }
        } else if ("EMPLOYER".equals(type)) {
            EmployerProfile ep = employerProfileMapper.selectOne(Wrappers.<EmployerProfile>lambdaQuery().eq(EmployerProfile::getUserId, userId).last("LIMIT 1"));
            if (ep != null && "APPROVED".equals(ep.getStatus())) {
                var ew = new LambdaUpdateWrapper<EmployerProfile>().eq(EmployerProfile::getId, ep.getId());
                if (StringUtils.hasText(request.getContactName())) ew.set(EmployerProfile::getContactName, request.getContactName());
                if (StringUtils.hasText(request.getContactPhone())) ew.set(EmployerProfile::getContactPhone, request.getContactPhone());
                employerProfileMapper.update(null, ew);
            } else if (ep != null) {
                throw new BizException(ResultCode.ILLEGAL_STATE, "单位尚未审核通过，请通过修改重提更新资料");
            }
        }
        return Result.ok();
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
