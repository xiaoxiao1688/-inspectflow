package com.xiaoxiao1688.inspectflow.inspection.dto;

public record InspectionRecordSubmitResponse(
        Long recordId,
        Long taskId,
        String result,
        boolean workOrderCreated,
        Long workOrderId
) {
}

