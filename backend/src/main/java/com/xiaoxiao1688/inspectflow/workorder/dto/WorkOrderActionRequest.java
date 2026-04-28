package com.xiaoxiao1688.inspectflow.workorder.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record WorkOrderActionRequest(
        @NotBlank(message = "processRemark cannot be blank")
        String processRemark,
        List<String> attachments
) {
}

