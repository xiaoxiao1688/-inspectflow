package com.xiaoxiao1688.inspectflow.metrology.dto;

import java.time.LocalDateTime;

public record MetrologyEventResponse(
        Long id,
        String eventChainId,
        Long assetId,
        String triggerType,
        String triggerReason,
        LocalDateTime timeWindowStart,
        LocalDateTime timeWindowEnd,
        String status,
        Integer totalImpactedRecords,
        Integer resolvedRecords,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt,
        String remark
) {
}
