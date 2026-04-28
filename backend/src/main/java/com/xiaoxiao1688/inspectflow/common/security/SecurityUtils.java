package com.xiaoxiao1688.inspectflow.common.security;

import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AuthUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser authUser)) {
            throw new BusinessException(4011, "current user not found");
        }
        return authUser;
    }

    public static boolean hasAnyRole(String... roles) {
        AuthUser authUser = currentUser();
        return authUser.roles().stream().anyMatch(role -> Arrays.asList(roles).contains(role));
    }
}
