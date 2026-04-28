package com.xiaoxiao1688.inspectflow.auth.dto;

public record LoginResponse(
        String token,
        Long userId,
        String nickname,
        String[] roles
) {
}

