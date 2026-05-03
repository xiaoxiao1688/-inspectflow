package com.xiaoxiao1688.inspectflow.metrology.dto;

import java.time.LocalDateTime;

public record ImpactedRecordResponse(
        Long id,
        Long eventId,
        String eventChainId,
        String recordType,
        Long recordId,
        String credibilityFlag,
        String reviewStatus,
        Integer isWorkOrderFrozen,
        Long recheckTaskId,
        String originalStatus,
        LocalDateTime resolvedAt,
        String resolveRemark,
        LocalDateTime createdAt
) {
}
