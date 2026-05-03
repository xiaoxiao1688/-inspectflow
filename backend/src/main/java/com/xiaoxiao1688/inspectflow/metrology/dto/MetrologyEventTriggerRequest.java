package com.xiaoxiao1688.inspectflow.metrology.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record MetrologyEventTriggerRequest(
        @NotNull(message = "Asset ID cannot be null")
        Long assetId,

        @NotBlank(message = "Trigger type cannot be blank")
        String triggerType,

        String triggerReason,

        LocalDateTime timeWindowStart,

        LocalDateTime timeWindowEnd,

        String remark
) {
}
