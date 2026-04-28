package com.xiaoxiao1688.inspectflow.auth.controller;

import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthProfileController {

    @GetMapping("/me")
    public ApiResponse<AuthUser> me(Authentication authentication) {
        return ApiResponse.success((AuthUser) authentication.getPrincipal());
    }
}
