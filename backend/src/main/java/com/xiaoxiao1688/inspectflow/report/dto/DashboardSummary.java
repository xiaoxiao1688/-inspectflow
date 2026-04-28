package com.xiaoxiao1688.inspectflow.report.dto;

public record DashboardSummary(
        int pendingWorkOrderCount,
        int newWorkOrderCount,
        int doneWorkOrderCount,
        int overdueWorkOrderCount,
        int totalAssetCount
) {
}
