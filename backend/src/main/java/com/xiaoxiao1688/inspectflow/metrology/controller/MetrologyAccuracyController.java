package com.xiaoxiao1688.inspectflow.metrology.controller;

import com.xiaoxiao1688.inspectflow.common.api.ApiResponse;
import com.xiaoxiao1688.inspectflow.metrology.dto.*;
import com.xiaoxiao1688.inspectflow.metrology.service.MetrologyAccuracyEngineService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/metrology")
public class MetrologyAccuracyController {

    private final MetrologyAccuracyEngineService engineService;

    public MetrologyAccuracyController(MetrologyAccuracyEngineService engineService) {
        this.engineService = engineService;
    }

    @PostMapping("/events/trigger")
    public ResponseEntity<ApiResponse<MetrologyEventResponse>> triggerEvent(
            @RequestBody MetrologyEventTriggerRequest request
    ) {
        MetrologyEventResponse response = engineService.triggerEvent(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/events/active")
    public ResponseEntity<ApiResponse<List<MetrologyEventResponse>>> listActiveEvents() {
        List<MetrologyEventResponse> events = engineService.listActiveEvents();
        return ResponseEntity.ok(ApiResponse.success(events));
    }

    @GetMapping("/events/{eventId}")
    public ResponseEntity<ApiResponse<MetrologyEventSummary>> getEventSummary(
            @PathVariable Long eventId
    ) {
        MetrologyEventSummary summary = engineService.getEventSummary(eventId);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    @GetMapping("/events/chain/{eventChainId}")
    public ResponseEntity<ApiResponse<List<ImpactedRecordResponse>>> getImpactedRecordsByChainId(
            @PathVariable String eventChainId
    ) {
        List<ImpactedRecordResponse> records = engineService.getImpactedRecordsByChainId(eventChainId);
        return ResponseEntity.ok(ApiResponse.success(records));
    }

    @PostMapping("/records/resolve")
    public ResponseEntity<ApiResponse<ImpactedRecordResponse>> resolveImpactedRecord(
            @RequestBody ResolveImpactedRecordRequest request
    ) {
        ImpactedRecordResponse response = engineService.resolveImpactedRecord(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/events/resolve")
    public ResponseEntity<ApiResponse<MetrologyEventResponse>> resolveEvent(
            @RequestBody ResolveEventRequest request
    ) {
        MetrologyEventResponse response = engineService.resolveEvent(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/audit")
    public ResponseEntity<ApiResponse<List<MetrologyEventResponse>>> getAuditTrail(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate
    ) {
        List<MetrologyEventResponse> events = engineService.getAuditTrail(startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success(events));
    }
}
