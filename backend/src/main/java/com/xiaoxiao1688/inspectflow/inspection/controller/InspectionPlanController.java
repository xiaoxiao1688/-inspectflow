package com.xiaoxiao1688.inspectflow.inspection.controller;

import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionPlanCreateRequest;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionPlanResponse;
import com.xiaoxiao1688.inspectflow.inspection.service.InspectionPlanService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/inspection-plans")
public class InspectionPlanController {

    private final InspectionPlanService inspectionPlanService;

    public InspectionPlanController(InspectionPlanService inspectionPlanService) {
        this.inspectionPlanService = inspectionPlanService;
    }

    @PostMapping
    public ApiResponse<InspectionPlanResponse> create(@Valid @RequestBody InspectionPlanCreateRequest request) {
        return ApiResponse.success(inspectionPlanService.create(request));
    }

    @PostMapping("/{id}/generate")
    public ApiResponse<List<Long>> generate(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate taskDate
    ) {
        return ApiResponse.success(inspectionPlanService.generateTasks(id, taskDate));
    }
}

