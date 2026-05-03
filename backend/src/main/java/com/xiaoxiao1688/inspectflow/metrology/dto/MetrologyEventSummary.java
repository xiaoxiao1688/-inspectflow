package com.xiaoxiao1688.inspectflow.metrology.dto;

import java.util.List;

public record MetrologyEventSummary(
        MetrologyEventResponse event,
        List<ImpactedRecordResponse> impactedRecords,
        Integer inspectionCount,
        Integer checkCount,
        Integer repairCount,
        Integer acceptanceCount,
        Integer qualityCount
) {
}
