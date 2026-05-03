package com.xiaoxiao1688.inspectflow.workorder.controller;

import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import com.xiaoxiao1688.inspectflow.workorder.dto.ComplianceReviewRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderActionRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderAssignRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderCreateRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderDetail;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderCommentCreateRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderCommentResponse;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderLogResponse;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderReviewRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderSummary;
import com.xiaoxiao1688.inspectflow.workorder.service.WorkOrderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/work-orders")
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    public WorkOrderController(WorkOrderService workOrderService) {
        this.workOrderService = workOrderService;
    }

    @PostMapping
    public ApiResponse<WorkOrderDetail> create(@Valid @RequestBody WorkOrderCreateRequest request) {
        return ApiResponse.success(workOrderService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','MAINTAINER','AUDITOR','USER')")
    public ApiResponse<List<WorkOrderSummary>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.success(workOrderService.list(status, keyword));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','MAINTAINER','AUDITOR','USER')")
    public ApiResponse<WorkOrderDetail> detail(@PathVariable Long id) {
        return ApiResponse.success(workOrderService.detail(id));
    }

    @GetMapping("/{id}/logs")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','MAINTAINER','AUDITOR','USER')")
    public ApiResponse<com.baomidou.mybatisplus.extension.plugins.pagination.Page<WorkOrderLogResponse>> listLogs(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.success(workOrderService.listLogs(id, page, size));
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<WorkOrderDetail> assign(
            @PathVariable Long id,
            @Valid @RequestBody WorkOrderAssignRequest request
    ) {
        return ApiResponse.success(workOrderService.assign(id, request));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','MAINTAINER')")
    public ApiResponse<WorkOrderDetail> accept(@PathVariable Long id) {
        return ApiResponse.success(workOrderService.accept(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','MAINTAINER')")
    public ApiResponse<WorkOrderDetail> complete(
            @PathVariable Long id,
            @Valid @RequestBody WorkOrderActionRequest request
    ) {
        return ApiResponse.success(workOrderService.complete(id, request));
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','AUDITOR')")
    public ApiResponse<WorkOrderDetail> review(
            @PathVariable Long id,
            @Valid @RequestBody WorkOrderReviewRequest request
    ) {
        return ApiResponse.success(workOrderService.review(id, request));
    }

    @PostMapping("/{id}/compliance-review")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','AUDITOR')")
    public ApiResponse<WorkOrderDetail> complianceReview(
            @PathVariable Long id,
            @Valid @RequestBody ComplianceReviewRequest request
    ) {
        return ApiResponse.success(workOrderService.complianceReview(id, request));
    }

    @PostMapping("/{id}/comments")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','MAINTAINER','AUDITOR','USER')")
    public ApiResponse<WorkOrderCommentResponse> createComment(
            @PathVariable Long id,
            @Valid @RequestBody WorkOrderCommentCreateRequest request
    ) {
        return ApiResponse.success(workOrderService.createComment(id, request));
    }

    @GetMapping("/{id}/comments")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','MAINTAINER','AUDITOR','USER')")
    public ApiResponse<com.baomidou.mybatisplus.extension.plugins.pagination.Page<WorkOrderCommentResponse>> listComments(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.success(workOrderService.listComments(id, page, size));
    }
}
