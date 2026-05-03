package com.xiaoxiao1688.inspectflow.metrology.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("metrology_accuracy_event")
public class MetrologyAccuracyEventEntity extends BaseEntity {

    private Long tenantId;
    private String eventChainId;
    private Long assetId;
    private String triggerType;
    private String triggerReason;
    private LocalDateTime timeWindowStart;
    private LocalDateTime timeWindowEnd;
    private String status;
    private Integer totalImpactedRecords;
    private Integer resolvedRecords;
    private LocalDateTime resolvedAt;
    private Long resolvedBy;
    private String remark;
    private Integer deleted;
}
