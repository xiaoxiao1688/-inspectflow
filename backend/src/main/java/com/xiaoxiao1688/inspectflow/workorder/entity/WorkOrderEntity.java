package com.xiaoxiao1688.inspectflow.workorder.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("work_order")
public class WorkOrderEntity extends BaseEntity {

    private Long tenantId;
    private Long projectId;
    private Long assetId;
    private Long sourceRecordId;
    private String orderNo;
    private String title;
    private String description;
    private String priority;
    private String status;
    private Long reporterUserId;
    private Long assigneeUserId;
    private LocalDateTime acceptedAt;
    private LocalDateTime completedAt;
    private LocalDateTime reviewedAt;
    private Integer complianceRisk;
    private String complianceRiskReason;
    private LocalDateTime complianceReviewedAt;
    private Long complianceReviewerUserId;
    private Integer deleted;
}
