package com.xiaoxiao1688.inspectflow.workorder.dto;

import java.time.LocalDate;

public record AssetCalibrationInfo(
        Long assetId,
        String assetName,
        String assetCode,
        Integer needsCalibration,
        LocalDate calibrationDueDate,
        String certificateNumber,
        Boolean isExpired,
        Long daysUntilExpiry
) {
}
