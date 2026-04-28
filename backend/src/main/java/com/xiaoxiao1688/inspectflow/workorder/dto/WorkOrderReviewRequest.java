package com.xiaoxiao1688.inspectflow.workorder.dto;

public record WorkOrderReviewRequest(
        boolean approved,
        String remark
) {
}
