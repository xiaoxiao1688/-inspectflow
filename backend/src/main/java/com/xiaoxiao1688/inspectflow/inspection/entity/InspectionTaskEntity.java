package com.xiaoxiao1688.inspectflow.inspection.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("inspection_task")
public class InspectionTaskEntity extends BaseEntity {

    private Long tenantId;
    private Long planId;
    private Long projectId;
    private Long pointId;
    private Long assigneeUserId;
    private LocalDate taskDate;
    private LocalDateTime executeStartAt;
    private LocalDateTime executeEndAt;
    private String status;
    private String sourceType;
    private Integer deleted;
}

