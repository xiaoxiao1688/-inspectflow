package com.xiaoxiao1688.inspectflow.asset.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record AssetCreateRequest(
        @NotBlank(message = "name cannot be blank")
        String name,
        @NotBlank(message = "code cannot be blank")
        String code,
        @NotBlank(message = "category cannot be blank")
        String category,
        String location,
        Long ownerUserId,
        Integer needsCalibration,
        LocalDate calibrationDueDate,
        String certificateNumber
) {
}

