package com.xiaoxiao1688.inspectflow.asset.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

@Data
@TableName("asset")
public class AssetEntity extends BaseEntity {

    private Long tenantId;
    private String name;
    private String code;
    private String category;
    private String location;
    private Long ownerUserId;
    private String status;
    private Integer deleted;
}

