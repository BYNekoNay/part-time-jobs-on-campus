package com.campus.workstudy.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.modules.auth.dto.ChangePasswordRequest;
import com.campus.workstudy.modules.auth.dto.LoginRequest;
import com.campus.workstudy.modules.auth.dto.RegisterRequest;
import com.campus.workstudy.modules.auth.dto.TokenResponse;
import com.campus.workstudy.modules.auth.dto.UserProfileVO;
import com.campus.workstudy.modules.auth.entity.EmployerProfile;
import com.campus.workstudy.modules.auth.entity.Role;
import com.campus.workstudy.modules.auth.entity.StudentProfile;
import com.campus.workstudy.modules.auth.entity.User;
import com.campus.workstudy.modules.auth.entity.UserRole;
import com.campus.workstudy.modules.auth.mapper.EmployerProfileMapper;
import com.campus.workstudy.modules.auth.mapper.PermissionMapper;
import com.campus.workstudy.modules.auth.mapper.RoleMapper;
import com.campus.workstudy.modules.auth.mapper.StudentProfileMapper;
import com.campus.workstudy.modules.auth.mapper.UserMapper;
import com.campus.workstudy.modules.auth.mapper.UserRoleMapper;
import com.campus.workstudy.modules.auth.service.AuthService;
import com.campus.workstudy.security.JwtTokenProvider;
import com.campus.workstudy.security.TokenVersionStore;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String ROLE_STUDENT = "STUDENT";
    private static final String ROLE_EMPLOYER = "EMPLOYER";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String REFRESH_KEY_PREFIX = "auth:refresh:";
    private static final String PERM_KEY_PREFIX = "auth:perms:";

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final EmployerProfileMapper employerProfileMapper;
    private final PermissionMapper permissionMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenVersionStore tokenVersionStore;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterRequest request) {
        String userType = request.getUserType();
        if (!ROLE_STUDENT.equals(userType) && !ROLE_EMPLOYER.equals(userType)) {
            throw new BizException(ResultCode.BAD_REQUEST, "用户类型仅支持 STUDENT/EMPLOYER");
        }
        validateProfileRequired(request, userType);

        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()));
        if (exists > 0) {
            throw new BizException(ResultCode.DATA_CONFLICT, "登录名已存在");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setUserType(userType);
        user.setStatus(STATUS_ACTIVE);
        userMapper.insert(user);

        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>().eq(Role::getRoleCode, userType));
        if (role == null) {
            throw new BizException(ResultCode.SYSTEM_ERROR, "角色配置缺失: " + userType);
        }
        UserRole userRole = new UserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        userRoleMapper.insert(userRole);

        if (ROLE_STUDENT.equals(userType)) {
            createStudentProfile(user, request);
        } else {
            createEmployerProfile(user, request);
        }
    }

    @Override
    public TokenResponse login(LoginRequest request) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        String lockKey = "login:lock:" + username;
        String failKey = "login:fail:" + username;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(lockKey))) {
            throw new BizException(ResultCode.BIZ_ERROR, "登录失败次数过多，请15分钟后再试", 429);
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            Long fails = redisTemplate.opsForValue().increment(failKey);
            if (fails == null) {
                fails = 1L;
            }
            if (fails == 1L) {
                redisTemplate.expire(failKey, Duration.ofMinutes(15));
            }
            if (fails >= 5L) {
                redisTemplate.opsForValue().set(lockKey, "1", Duration.ofMinutes(15));
                redisTemplate.delete(failKey);
                throw new BizException(ResultCode.BIZ_ERROR, "登录失败次数过多，请15分钟后再试", 429);
            }
            throw new BizException(ResultCode.BAD_CREDENTIALS, "账号或密码错误，还可尝试 " + (5 - fails) + " 次");
        }
        if (!STATUS_ACTIVE.equals(user.getStatus())) {
            throw new BizException(ResultCode.ACCOUNT_FROZEN);
        }
        redisTemplate.delete(failKey);
        // 单端登录策略：新登录使旧 access token 立即失效，并覆盖唯一 refresh token
        tokenVersionStore.increment(user.getId());
        return issueTokens(user);
    }

    @Override
    public TokenResponse refresh(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            throw new BizException(ResultCode.UNAUTHORIZED, "缺少 refresh token", 401);
        }
        Claims claims;
        try {
            claims = jwtTokenProvider.parse(refreshToken);
        } catch (Exception e) {
            throw new BizException(ResultCode.TOKEN_INVALID, null, 401);
        }
        if (!jwtTokenProvider.isRefreshToken(claims)) {
            throw new BizException(ResultCode.TOKEN_INVALID, "请使用 refresh token", 401);
        }

        Long userId = Long.valueOf(claims.getSubject());
        String redisKey = REFRESH_KEY_PREFIX + userId;
        Object cached = redisTemplate.opsForValue().get(redisKey);
        if (cached == null || !refreshToken.equals(cached.toString())) {
            throw new BizException(ResultCode.TOKEN_INVALID, "刷新令牌已失效，请重新登录", 401);
        }

        User user = userMapper.selectById(userId);
        if (user == null || !STATUS_ACTIVE.equals(user.getStatus())) {
            throw new BizException(ResultCode.ACCOUNT_FROZEN);
        }
        redisTemplate.delete(redisKey);
        return issueTokens(user);
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BizException(ResultCode.BAD_REQUEST, "原密码不正确");
        }
        User update = new User();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(update);
        redisTemplate.delete(REFRESH_KEY_PREFIX + userId);
        // 改密后旧 access token 立即失效
        tokenVersionStore.increment(userId);
    }

    @Override
    public List<String> getPermissions(Long userId) {
        String key = PERM_KEY_PREFIX + userId;
        Set<Object> cached = redisTemplate.opsForSet().members(key);
        if (cached != null && !cached.isEmpty()) {
            return cached.stream().map(Object::toString).sorted().toList();
        }
        List<String> perms = permissionMapper.selectPermCodesByUserId(userId);
        if (perms.isEmpty()) {
            return Collections.emptyList();
        }
        redisTemplate.opsForSet().add(key, perms.toArray());
        redisTemplate.expire(key, Duration.ofDays(1));
        return perms;
    }

    @Override
    public UserProfileVO getProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND, "用户不存在");
        }
        Object profile = null;
        if (ROLE_STUDENT.equals(user.getUserType())) {
            profile = studentProfileMapper.selectOne(new LambdaQueryWrapper<StudentProfile>()
                    .eq(StudentProfile::getUserId, userId));
        } else if (ROLE_EMPLOYER.equals(user.getUserType())) {
            profile = employerProfileMapper.selectOne(new LambdaQueryWrapper<EmployerProfile>()
                    .eq(EmployerProfile::getUserId, userId));
        }
        return UserProfileVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .phone(user.getPhone())
                .email(user.getEmail())
                .userType(user.getUserType())
                .status(user.getStatus())
                .lastLoginTime(user.getLastLoginTime())
                .profile(profile)
                .build();
    }

    @Override
    public void logout(Long userId) {
        redisTemplate.delete(REFRESH_KEY_PREFIX + userId);
        redisTemplate.delete(PERM_KEY_PREFIX + userId);
        // 登出后旧 access token 立即失效
        tokenVersionStore.increment(userId);
    }

    private TokenResponse issueTokens(User user) {
        String accessToken = jwtTokenProvider.createAccessToken(
                user.getId(), user.getUserType(), user.getUsername(), tokenVersionStore.current(user.getId()));
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getId());

        String refreshKey = REFRESH_KEY_PREFIX + user.getId();
        redisTemplate.opsForValue().set(refreshKey, refreshToken, Duration.ofSeconds(jwtTokenProvider.refreshExpireSeconds()));

        List<String> permissions = getPermissions(user.getId());

        User update = new User();
        update.setId(user.getId());
        update.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(update);

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(user.getId())
                .userType(user.getUserType())
                .nickname(user.getNickname())
                .permissions(permissions)
                .build();
    }

    private void createStudentProfile(User user, RegisterRequest request) {
        StudentProfile profile = new StudentProfile();
        profile.setUserId(user.getId());
        profile.setStudentNo(StringUtils.hasText(request.getStudentNo()) ? request.getStudentNo() : request.getUsername());
        profile.setName(request.getName());
        profile.setCollege(request.getCollege());
        profile.setMajor(request.getMajor());
        profile.setGender(request.getGender());
        profile.setPhone(request.getPhone());
        profile.setReputationScore(new BigDecimal("100.00"));
        studentProfileMapper.insert(profile);
    }

    private void createEmployerProfile(User user, RegisterRequest request) {
        EmployerProfile profile = new EmployerProfile();
        profile.setUserId(user.getId());
        profile.setUnitName(request.getUnitName());
        profile.setUnitType(request.getUnitType());
        profile.setCategory(request.getCategory());
        profile.setContactName(request.getContactName());
        profile.setContactPhone(request.getContactPhone());
        profile.setStatus("PENDING_REVIEW");
        // 新注册单位初始信誉分 100，按等级规则对应 S 档（后续随信誉分变动自动重算）
        profile.setReputationLevel("S");
        profile.setReputationScore(new BigDecimal("100.00"));
        employerProfileMapper.insert(profile);
    }

    private void validateProfileRequired(RegisterRequest request, String userType) {
        if (ROLE_STUDENT.equals(userType)) {
            if (!StringUtils.hasText(request.getStudentNo()) || !StringUtils.hasText(request.getName())
                    || !StringUtils.hasText(request.getCollege()) || !StringUtils.hasText(request.getMajor())) {
                throw new BizException(ResultCode.BAD_REQUEST, "学生注册须填写学号/姓名/学院/专业");
            }
        } else {
            if (!StringUtils.hasText(request.getUnitName()) || !StringUtils.hasText(request.getUnitType())
                    || !StringUtils.hasText(request.getContactName()) || !StringUtils.hasText(request.getContactPhone())) {
                throw new BizException(ResultCode.BAD_REQUEST, "单位注册须填写单位名称/类型/负责人/联系方式");
            }
        }
    }
}
