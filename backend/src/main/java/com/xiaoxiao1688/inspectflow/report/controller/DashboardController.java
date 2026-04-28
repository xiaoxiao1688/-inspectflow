package com.xiaoxiao1688.inspectflow.report.controller;

import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import com.xiaoxiao1688.inspectflow.report.dto.DashboardSummary;
import com.xiaoxiao1688.inspectflow.report.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('TENANT_ADMIN','AUDITOR')")
    public ApiResponse<DashboardSummary> dashboard() {
        return ApiResponse.success(dashboardService.summary());
    }
}
