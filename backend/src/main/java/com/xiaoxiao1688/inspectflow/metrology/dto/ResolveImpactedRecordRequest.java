package com.xiaoxiao1688.inspectflow.metrology.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ResolveImpactedRecordRequest(
        @NotNull(message = "Impacted record ID cannot be null")
        Long impactedRecordId,

        @NotBlank(message = "Review status cannot be blank")
        String reviewStatus,

        String resolveRemark
) {
}
