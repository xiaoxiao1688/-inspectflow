package com.xiaoxiao1688.inspectflow.inspection.controller;

import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionTaskSummary;
import com.xiaoxiao1688.inspectflow.inspection.service.InspectionTaskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inspection-tasks")
public class InspectionTaskController {

    private final InspectionTaskService inspectionTaskService;

    public InspectionTaskController(InspectionTaskService inspectionTaskService) {
        this.inspectionTaskService = inspectionTaskService;
    }

    @GetMapping
    public ApiResponse<List<InspectionTaskSummary>> list(
            @RequestParam(defaultValue = "PENDING") String status
    ) {
        return ApiResponse.success(inspectionTaskService.listByStatus(status));
    }
}
