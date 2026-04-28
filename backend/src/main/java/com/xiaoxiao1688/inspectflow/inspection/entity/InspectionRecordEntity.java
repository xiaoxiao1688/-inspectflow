package com.xiaoxiao1688.inspectflow.inspection.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xiaoxiao1688.inspectflow.common.model.BaseEntity;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("inspection_record")
public class InspectionRecordEntity extends BaseEntity {

    private Long tenantId;
    private Long taskId;
    private Long pointId;
    private Long inspectorUserId;
    private String result;
    private String remark;
    private LocalDateTime submittedAt;
    private Integer deleted;
}

