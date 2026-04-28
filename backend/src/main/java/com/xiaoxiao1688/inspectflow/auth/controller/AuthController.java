package com.xiaoxiao1688.inspectflow.auth.controller;

import com.xiaoxiao1688.inspectflow.auth.dto.LoginRequest;
import com.xiaoxiao1688.inspectflow.auth.dto.LoginResponse;
import com.xiaoxiao1688.inspectflow.auth.service.AuthService;
import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import jakarta.validation.Valid;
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
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }
}
