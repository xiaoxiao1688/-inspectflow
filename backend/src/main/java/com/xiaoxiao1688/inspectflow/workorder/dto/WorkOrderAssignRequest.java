package com.xiaoxiao1688.inspectflow.workorder.dto;

import jakarta.validation.constraints.NotNull;

public record WorkOrderAssignRequest(
        @NotNull(message = "assigneeUserId cannot be null")
        Long assigneeUserId,
        String remark
) {
}

