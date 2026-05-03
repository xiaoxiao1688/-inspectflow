package com.xiaoxiao1688.inspectflow.metrology.dto;

import jakarta.validation.constraints.NotNull;

public record ResolveEventRequest(
        @NotNull(message = "Event ID cannot be null")
        Long eventId,

        String remark
) {
}
