package com.xiaoxiao1688.inspectflow.inspection.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

import java.time.LocalTime;

@Data
@TableName("inspection_plan")
public class InspectionPlanEntity extends BaseEntity {

    private Long tenantId;
    private Long projectId;
    private String name;
    private String frequencyType;
    private String cronExpr;
    private LocalTime executeStartTime;
    private LocalTime executeEndTime;
    private Long assigneeUserId;
    private String status;
    private Integer deleted;
}

