package com.xiaoxiao1688.inspectflow.inspection.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record InspectionPlanCreateRequest(
        @NotNull(message = "projectId cannot be null")
        Long projectId,
        @NotBlank(message = "name cannot be blank")
        String name,
        @NotBlank(message = "frequencyType cannot be blank")
        String frequencyType,
        String cronExpr,
        String executeStartTime,
        String executeEndTime,
        Long assigneeUserId,
        @NotEmpty(message = "pointIds cannot be empty")
        List<Long> pointIds
) {
}

