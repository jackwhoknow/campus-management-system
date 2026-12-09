package com.campus.auth.controller;

import com.campus.auth.dto.LoginRequest;
import com.campus.auth.dto.RefreshRequest;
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

    @PostMapping("/refresh")
    public R<LoginVO> refresh(@RequestBody @Valid RefreshRequest request) {
        return R.ok(authService.refresh(request.getRefreshToken()));
    }

    @GetMapping("/me")
    public R<LoginVO> me() {
        return R.ok(authService.me(AuthContext.userId()));
    }

    @PostMapping("/logout")
    public R<Void> logout() {
        authService.logout(AuthContext.userId());
        return R.ok();
    }
}
