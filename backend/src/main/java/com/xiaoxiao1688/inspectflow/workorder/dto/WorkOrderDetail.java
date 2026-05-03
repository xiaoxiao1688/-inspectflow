package com.xiaoxiao1688.inspectflow.workorder.dto;

public record WorkOrderDetail(
        Long id,
        String orderNo,
        Long assetId,
        String title,
        String description,
        String priority,
        String status,
        Long assigneeUserId,
        Integer complianceRisk,
        String complianceRiskReason,
        AssetCalibrationInfo calibrationInfo
) {
}
