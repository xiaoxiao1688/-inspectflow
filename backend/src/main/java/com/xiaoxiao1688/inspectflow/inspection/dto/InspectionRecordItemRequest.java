package com.xiaoxiao1688.inspectflow.inspection.dto;

import jakarta.validation.constraints.NotBlank;

public record InspectionRecordItemRequest(
        @NotBlank(message = "itemName cannot be blank")
        String itemName,
        @NotBlank(message = "itemResult cannot be blank")
        String itemResult,
        String itemValue
) {
}

