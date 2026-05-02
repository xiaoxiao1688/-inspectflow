package com.xiaoxiao1688.inspectflow.workorder.dto;

import java.time.LocalDateTime;

public record WorkOrderCommentResponse(
        Long id,
        Long workOrderId,
        Long commenterUserId,
        String commenterNickname,
        String content,
        LocalDateTime createdAt
) {
}
