package com.xiaoxiao1688.inspectflow.inspection.controller;

import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionRecordSubmitRequest;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionRecordSubmitResponse;
import com.xiaoxiao1688.inspectflow.inspection.service.InspectionRecordService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inspection-records")
public class InspectionRecordController {

    private final InspectionRecordService inspectionRecordService;

    public InspectionRecordController(InspectionRecordService inspectionRecordService) {
        this.inspectionRecordService = inspectionRecordService;
    }

    @PostMapping
    public ApiResponse<InspectionRecordSubmitResponse> submit(@Valid @RequestBody InspectionRecordSubmitRequest request) {
        return ApiResponse.success(inspectionRecordService.submit(request));
    }
}
