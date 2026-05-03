package com.xiaoxiao1688.inspectflow.metrology.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("impacted_record")
public class ImpactedRecordEntity extends BaseEntity {

    private Long tenantId;
    private Long eventId;
    private String eventChainId;
    private String recordType;
    private Long recordId;
    private String credibilityFlag;
    private String reviewStatus;
    private Integer isWorkOrderFrozen;
    private Long recheckTaskId;
    private String originalStatus;
    private LocalDateTime resolvedAt;
    private Long resolvedBy;
    private String resolveRemark;
    private Integer deleted;
}
