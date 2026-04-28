package com.xiaoxiao1688.inspectflow.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

@Data
@TableName("user_account")
public class UserAccountEntity extends BaseEntity {

    private Long tenantId;
    private String username;
    private String passwordHash;
    private String nickname;
    private String mobile;
    private String status;
    private Integer deleted;
}

