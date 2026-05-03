package com.xiaoxiao1688.inspectflow.asset.dto;

import java.time.LocalDate;

public record AssetResponse(
        Long id,
        String name,
        String code,
        String category,
        String location,
        Long ownerUserId,
        String status,
        Integer needsCalibration,
        LocalDate calibrationDueDate,
        String certificateNumber
) {
}

