package com.campus.workstudy.security;

import com.campus.workstudy.common.context.UserContext;
import com.campus.workstudy.common.exception.BizException;
import com.campus.workstudy.common.result.ResultCode;
import com.campus.workstudy.security.annotation.RequirePermission;
import com.campus.workstudy.security.annotation.RequireRole;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String PERM_CACHE_PREFIX = "auth:perms:";

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenVersionStore tokenVersionStore;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new BizException(ResultCode.UNAUTHORIZED, "未携带访问令牌", 401);
        }

        Claims claims;
        try {
            claims = jwtTokenProvider.parse(header.substring(BEARER_PREFIX.length()));
        } catch (Exception e) {
            throw new BizException(ResultCode.TOKEN_INVALID, null, 401);
        }
        if (jwtTokenProvider.isRefreshToken(claims)) {
            throw new BizException(ResultCode.TOKEN_INVALID, "请使用 access token", 401);
        }

        Long userId = Long.valueOf(claims.getSubject());
        if (jwtTokenProvider.tokenVersion(claims) != tokenVersionStore.current(userId)) {
            throw new BizException(ResultCode.TOKEN_INVALID, "登录状态已失效，请重新登录", 401);
        }
        String userType = claims.get("userType", String.class);
        String username = claims.get("username", String.class);
        UserContext.set(new UserContext.LoginUser(userId, userType, username));

        checkRole(handlerMethod, userType);
        checkPermission(handlerMethod, userId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private void checkRole(HandlerMethod handlerMethod, String userType) {
        RequireRole role = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (role == null) {
            role = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (role != null && Arrays.stream(role.value()).noneMatch(userType::equals)) {
            throw new BizException(ResultCode.FORBIDDEN, "角色无权访问", 403);
        }
    }

    private void checkPermission(HandlerMethod handlerMethod, Long userId) {
        RequirePermission perm = handlerMethod.getMethodAnnotation(RequirePermission.class);
        if (perm == null) {
            perm = handlerMethod.getBeanType().getAnnotation(RequirePermission.class);
        }
        if (perm == null) {
            return;
        }
        Set<Object> owned = redisTemplate.opsForSet().members(PERM_CACHE_PREFIX + userId);
        for (String required : perm.value()) {
            if (owned == null || !owned.contains(required)) {
                throw new BizException(ResultCode.FORBIDDEN, "缺少权限点: " + required, 403);
            }
        }
    }
}