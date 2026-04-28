package com.xiaoxiao1688.inspectflow.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoxiao1688.inspectflow.auth.dto.LoginRequest;
import com.xiaoxiao1688.inspectflow.auth.dto.LoginResponse;
import com.xiaoxiao1688.inspectflow.auth.entity.RoleEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserAccountEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserRoleEntity;
import com.xiaoxiao1688.inspectflow.auth.mapper.RoleMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserAccountMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserRoleMapper;
import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    private final UserAccountMapper userAccountMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(
            UserAccountMapper userAccountMapper,
            UserRoleMapper userRoleMapper,
            RoleMapper roleMapper,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService
    ) {
        this.userAccountMapper = userAccountMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    public LoginResponse login(LoginRequest request) {
        UserAccountEntity user = userAccountMapper.selectOne(new LambdaQueryWrapper<UserAccountEntity>()
                .eq(UserAccountEntity::getUsername, request.username())
                .eq(UserAccountEntity::getDeleted, 0)
                .last("limit 1"));
        if (user == null) {
            throw new BusinessException(4002, "username or password is invalid");
        }
        if (!"ENABLED".equalsIgnoreCase(user.getStatus())) {
            throw new BusinessException(4003, "user is disabled");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(4002, "username or password is invalid");
        }

        List<String> roles = loadRoleCodes(user.getId());
        AuthUser authUser = new AuthUser(
                user.getId(),
                user.getTenantId(),
                user.getUsername(),
                user.getNickname(),
                roles
        );

        return new LoginResponse(
                jwtTokenService.generateToken(authUser),
                user.getId(),
                user.getNickname(),
                roles.toArray(String[]::new)
        );
    }

    private List<String> loadRoleCodes(Long userId) {
        List<UserRoleEntity> userRoles = userRoleMapper.selectList(new LambdaQueryWrapper<UserRoleEntity>()
                .eq(UserRoleEntity::getUserId, userId));
        if (userRoles.isEmpty()) {
            return List.of("USER");
        }
        Set<Long> roleIds = userRoles.stream().map(UserRoleEntity::getRoleId).collect(java.util.stream.Collectors.toSet());
        List<RoleEntity> roles = roleMapper.selectList(new LambdaQueryWrapper<RoleEntity>()
                .in(RoleEntity::getId, roleIds)
                .eq(RoleEntity::getDeleted, 0));
        if (roles.isEmpty()) {
            return List.of("USER");
        }
        return roles.stream()
                .map(RoleEntity::getRoleCode)
                .sorted()
                .toList();
    }
}

