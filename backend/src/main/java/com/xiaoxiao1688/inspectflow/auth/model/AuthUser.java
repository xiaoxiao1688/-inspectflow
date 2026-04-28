package com.xiaoxiao1688.inspectflow.auth.model;

import java.util.List;

public record AuthUser(
        Long userId,
        Long tenantId,
        String username,
        String nickname,
        List<String> roles
) {
}

