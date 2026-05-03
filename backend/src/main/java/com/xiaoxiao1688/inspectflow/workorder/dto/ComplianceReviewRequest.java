package com.xiaoxiao1688.inspectflow.workorder.dto;

import jakarta.validation.constraints.NotBlank;

public record ComplianceReviewRequest(
        boolean approved,
        @NotBlank(message = "remark cannot be blank")
        String remark
) {
}
