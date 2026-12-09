package com.campus.auth.controller;

import com.campus.auth.dto.LoginRequest;
import com.campus.auth.service.AuthService;
import com.campus.auth.vo.LoginVO;
import com.campus.common.R;
import com.campus.security.AuthContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<LoginVO> login(@RequestBody @Valid LoginRequest request) {
        return R.ok(authService.login(request.getUsername(), request.getPassword()));
    }

    @GetMapping("/me")
    public R<LoginVO> me() {
        return R.ok(authService.me(AuthContext.userId()));
    }

    @PostMapping("/logout")
    public R<Void> logout() {
        // 无状态 JWT：前端清除 token 即可，此处保留接口便于后续接入黑名单/审计
        return R.ok();
    }
}
