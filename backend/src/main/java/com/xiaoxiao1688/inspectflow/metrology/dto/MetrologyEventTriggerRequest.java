package com.xiaoxiao1688.inspectflow.metrology.dto;

import java.time.LocalDateTime;

public record MetrologyEventTriggerRequest(
        Long assetId,
        String triggerType,
        String triggerReason,
        LocalDateTime timeWindowStart,
        LocalDateTime timeWindowEnd,
        String remark
) {
}
