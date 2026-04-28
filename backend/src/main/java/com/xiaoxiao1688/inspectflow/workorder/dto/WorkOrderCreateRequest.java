package com.xiaoxiao1688.inspectflow.workorder.dto;

import jakarta.validation.constraints.NotBlank;

public record WorkOrderCreateRequest(
        Long assetId,
        Long sourceRecordId,
        @NotBlank(message = "title cannot be blank")
        String title,
        @NotBlank(message = "priority cannot be blank")
        String priority,
        String description
) {
}
