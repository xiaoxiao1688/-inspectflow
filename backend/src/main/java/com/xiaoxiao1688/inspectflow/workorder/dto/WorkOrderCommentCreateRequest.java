package com.xiaoxiao1688.inspectflow.workorder.dto;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.Length;

public record WorkOrderCommentCreateRequest(
        @NotBlank(message = "content cannot be blank")
        @Length(max = 1000, message = "content must be at most 1000 characters")
        String content
) {
}
