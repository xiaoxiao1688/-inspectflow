package com.xiaoxiao1688.inspectflow.inspection.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("inspection_record_item")
public class InspectionRecordItemEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long recordId;
    private String itemName;
    private String itemResult;
    private String itemValue;
    private LocalDateTime createdAt;
}
