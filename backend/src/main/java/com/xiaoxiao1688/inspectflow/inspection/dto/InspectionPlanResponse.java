package com.xiaoxiao1688.inspectflow.inspection.dto;

import java.util.List;

public record InspectionPlanResponse(
        Long id,
        Long projectId,
        String name,
        String frequencyType,
        Long assigneeUserId,
        List<Long> pointIds
) {
}

