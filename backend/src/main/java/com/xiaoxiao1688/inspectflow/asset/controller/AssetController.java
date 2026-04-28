package com.xiaoxiao1688.inspectflow.asset.controller;

import com.xiaoxiao1688.inspectflow.asset.dto.AssetCreateRequest;
import com.xiaoxiao1688.inspectflow.asset.dto.AssetResponse;
import com.xiaoxiao1688.inspectflow.asset.service.AssetService;
import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<AssetResponse> create(@Valid @RequestBody AssetCreateRequest request) {
        return ApiResponse.success(assetService.create(request));
    }

    @GetMapping
    public ApiResponse<List<AssetResponse>> list(@RequestParam(required = false) String keyword) {
        return ApiResponse.success(assetService.list(keyword));
    }
}
