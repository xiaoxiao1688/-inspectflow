package com.xiaoxiao1688.inspectflow.inspection.dto;

public record InspectionTaskSummary(
        Long id,
        String planName,
        String pointName,
        String taskDate,
        String status,
        Long assigneeUserId
) {
}

