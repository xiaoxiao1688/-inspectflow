package com.xiaoxiao1688.inspectflow.workorder.dto;

import java.time.LocalDateTime;

public record WorkOrderLogResponse(
        Long id,
        String actionType,
        Long operatorUserId,
        String operatorNickname,
        String fromStatus,
        String toStatus,
        String remark,
        LocalDateTime createdAt
) {
}
