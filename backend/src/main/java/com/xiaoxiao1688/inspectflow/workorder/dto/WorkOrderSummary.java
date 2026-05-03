package com.xiaoxiao1688.inspectflow.workorder.dto;

import java.time.LocalDateTime;

public record WorkOrderSummary(
        Long id,
        String orderNo,
        Long assetId,
        String title,
        String priority,
        String status,
        Long reporterUserId,
        Long assigneeUserId,
        LocalDateTime createdAt,
        Integer complianceRisk
) {
}
