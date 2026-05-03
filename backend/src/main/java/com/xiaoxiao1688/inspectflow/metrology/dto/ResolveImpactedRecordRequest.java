package com.xiaoxiao1688.inspectflow.metrology.dto;

public record ResolveImpactedRecordRequest(
        Long impactedRecordId,
        String reviewStatus,
        String resolveRemark
) {
}
