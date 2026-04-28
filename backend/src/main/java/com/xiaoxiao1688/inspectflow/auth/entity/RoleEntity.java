package com.xiaoxiao1688.inspectflow.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

@Data
@TableName("role")
public class RoleEntity extends BaseEntity {

    private Long tenantId;
    private String roleCode;
    private String roleName;
    private Integer deleted;
}

