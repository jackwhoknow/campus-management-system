package com.campus.security;

import com.campus.common.R;
import com.campus.system.entity.SysUser;
import com.campus.system.mapper.SysUserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final SysUserMapper userMapper;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtUtil jwtUtil, SysUserMapper userMapper, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            write(response, 401, "未登录或登录已失效");
            return false;
        }

        CurrentUser user;
        try {
            Claims claims = jwtUtil.parseAccess(header.substring(7));
            Long userId = Long.valueOf(claims.getSubject());
            SysUser dbUser = userMapper.selectById(userId);
            if (dbUser == null || dbUser.getStatus() == null || dbUser.getStatus() != 1) {
                write(response, 401, "账号不存在或已停用，请重新登录");
                return false;
            }
            int currentVersion = dbUser.getTokenVersion() == null ? 0 : dbUser.getTokenVersion();
            Number claimVersion = claims.get("tv", Number.class);
            if (claimVersion == null || claimVersion.intValue() != currentVersion) {
                write(response, 401, "登录已失效，请重新登录");
                return false;
            }
            user = new CurrentUser();
            user.setId(userId);
            user.setUsername(claims.get("username", String.class));
            user.setRealName(claims.get("realName", String.class));
            user.setRoles(split(claims.get("roles", String.class)));
            user.setPerms(split(claims.get("perms", String.class)));
        } catch (Exception e) {
            write(response, 401, "登录已失效，请重新登录");
            return false;
        }
        AuthContext.set(user);

        RequirePermission required = AnnotatedElementUtils.findMergedAnnotation(
                handlerMethod.getMethod(), RequirePermission.class);
        if (required == null) {
            required = AnnotatedElementUtils.findMergedAnnotation(
                    handlerMethod.getBeanType(), RequirePermission.class);
        }
        if (required != null && !user.isSuperAdmin() && !user.getPerms().contains(required.value())) {
            write(response, 403, "没有操作权限：" + required.value());
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        AuthContext.clear();
    }

    private Set<String> split(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private void write(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(status, message)));
    }
}
