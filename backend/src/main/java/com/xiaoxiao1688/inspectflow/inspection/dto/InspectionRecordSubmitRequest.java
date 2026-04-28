package com.xiaoxiao1688.inspectflow.inspection.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record InspectionRecordSubmitRequest(
        @NotNull(message = "taskId cannot be null")
        Long taskId,
        @NotBlank(message = "result cannot be blank")
        String result,
        String remark,
        List<String> attachments,
        @Valid
        List<InspectionRecordItemRequest> items
) {
}

