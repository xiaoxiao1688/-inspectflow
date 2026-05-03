package com.xiaoxiao1688.inspectflow.metrology.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoxiao1688.inspectflow.asset.entity.AssetEntity;
import com.xiaoxiao1688.inspectflow.asset.mapper.AssetMapper;
import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import com.xiaoxiao1688.inspectflow.common.security.SecurityUtils;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionRecordEntity;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionRecordMapper;
import com.xiaoxiao1688.inspectflow.metrology.dto.*;
import com.xiaoxiao1688.inspectflow.metrology.entity.ImpactedRecordEntity;
import com.xiaoxiao1688.inspectflow.metrology.entity.MetrologyAccuracyEventEntity;
import com.xiaoxiao1688.inspectflow.metrology.mapper.ImpactedRecordMapper;
import com.xiaoxiao1688.inspectflow.metrology.mapper.MetrologyAccuracyEventMapper;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class MetrologyAccuracyEngineService {

    public static final String TRIGGER_TYPE_CALIBRATION_EXPIRED = "CALIBRATION_EXPIRED";
    public static final String TRIGGER_TYPE_CERTIFICATE_REVOKED = "CERTIFICATE_REVOKED";
    public static final String TRIGGER_TYPE_SUSPECTED_INACCURACY = "SUSPECTED_INACCURACY";

    public static final String RECORD_TYPE_INSPECTION = "INSPECTION";
    public static final String RECORD_TYPE_CHECK = "CHECK";
    public static final String RECORD_TYPE_REPAIR = "REPAIR";
    public static final String RECORD_TYPE_ACCEPTANCE = "ACCEPTANCE";
    public static final String RECORD_TYPE_QUALITY = "QUALITY";

    public static final String CREDIBILITY_FLAG_NORMAL = "NORMAL";
    public static final String CREDIBILITY_FLAG_QUESTIONABLE = "QUESTIONABLE";
    public static final String CREDIBILITY_FLAG_INVALID = "INVALID";

    public static final String REVIEW_STATUS_PENDING = "PENDING";
    public static final String REVIEW_STATUS_REVIEWING = "REVIEWING";
    public static final String REVIEW_STATUS_APPROVED = "APPROVED";
    public static final String REVIEW_STATUS_REJECTED = "REJECTED";

    public static final String EVENT_STATUS_ACTIVE = "ACTIVE";
    public static final String EVENT_STATUS_RESOLVED = "RESOLVED";
    public static final String EVENT_STATUS_CLOSED = "CLOSED";

    private static final int DEFAULT_TIME_WINDOW_DAYS = 30;

    private final MetrologyAccuracyEventMapper eventMapper;
    private final ImpactedRecordMapper impactedRecordMapper;
    private final AssetMapper assetMapper;
    private final InspectionRecordMapper inspectionRecordMapper;
    private final WorkOrderMapper workOrderMapper;

    public MetrologyAccuracyEngineService(
            MetrologyAccuracyEventMapper eventMapper,
            ImpactedRecordMapper impactedRecordMapper,
            AssetMapper assetMapper,
            InspectionRecordMapper inspectionRecordMapper,
            WorkOrderMapper workOrderMapper
    ) {
        this.eventMapper = eventMapper;
        this.impactedRecordMapper = impactedRecordMapper;
        this.assetMapper = assetMapper;
        this.inspectionRecordMapper = inspectionRecordMapper;
        this.workOrderMapper = workOrderMapper;
    }

    @Transactional
    public MetrologyEventResponse triggerEvent(MetrologyEventTriggerRequest request) {
        AuthUser currentUser = SecurityUtils.currentUser();
        Long tenantId = currentUser.tenantId();

        AssetEntity asset = assetMapper.selectOne(new LambdaQueryWrapper<AssetEntity>()
                .eq(AssetEntity::getId, request.assetId())
                .eq(AssetEntity::getTenantId, tenantId)
                .eq(AssetEntity::getDeleted, 0)
                .last("limit 1"));

        if (asset == null) {
            throw new BusinessException("Asset not found");
        }

        LocalDateTime timeWindowStart = request.timeWindowStart();
        LocalDateTime timeWindowEnd = request.timeWindowEnd();

        if (timeWindowEnd == null) {
            timeWindowEnd = LocalDateTime.now();
        }
        if (timeWindowStart == null) {
            timeWindowStart = timeWindowEnd.minusDays(DEFAULT_TIME_WINDOW_DAYS);
        }

        String eventChainId = generateEventChainId();

        MetrologyAccuracyEventEntity event = new MetrologyAccuracyEventEntity();
        event.setTenantId(tenantId);
        event.setEventChainId(eventChainId);
        event.setAssetId(request.assetId());
        event.setTriggerType(request.triggerType());
        event.setTriggerReason(buildTriggerReason(request, asset));
        event.setTimeWindowStart(timeWindowStart);
        event.setTimeWindowEnd(timeWindowEnd);
        event.setStatus(EVENT_STATUS_ACTIVE);
        event.setTotalImpactedRecords(0);
        event.setResolvedRecords(0);
        event.setRemark(request.remark());
        event.setDeleted(0);
        eventMapper.insert(event);

        List<ImpactedRecordEntity> impactedRecords = traceImpactedRecords(
                tenantId,
                event.getId(),
                eventChainId,
                request.assetId(),
                timeWindowStart,
                timeWindowEnd
        );

        for (ImpactedRecordEntity record : impactedRecords) {
            impactedRecordMapper.insert(record);
            applyImpactedRecordActions(record);
        }

        event.setTotalImpactedRecords(impactedRecords.size());
        eventMapper.updateById(event);

        return toEventResponse(event);
    }

    private String buildTriggerReason(MetrologyEventTriggerRequest request, AssetEntity asset) {
        String baseReason = request.triggerReason();
        if (baseReason == null || baseReason.isBlank()) {
            switch (request.triggerType()) {
                case TRIGGER_TYPE_CALIBRATION_EXPIRED:
                    baseReason = "Asset calibration expired. Certificate: " +
                            (asset.getCertificateNumber() != null ? asset.getCertificateNumber() : "N/A");
                    break;
                case TRIGGER_TYPE_CERTIFICATE_REVOKED:
                    baseReason = "Asset certificate revoked. Certificate: " +
                            (asset.getCertificateNumber() != null ? asset.getCertificateNumber() : "N/A");
                    break;
                case TRIGGER_TYPE_SUSPECTED_INACCURACY:
                    baseReason = "Suspected metrology inaccuracy detected for asset";
                    break;
                default:
                    baseReason = "Metrology accuracy issue detected";
            }
        }
        return baseReason;
    }

    private List<ImpactedRecordEntity> traceImpactedRecords(
            Long tenantId,
            Long eventId,
            String eventChainId,
            Long assetId,
            LocalDateTime windowStart,
            LocalDateTime windowEnd
    ) {
        List<ImpactedRecordEntity> records = new ArrayList<>();

        records.addAll(traceInspectionRecords(tenantId, eventId, eventChainId, assetId, windowStart, windowEnd));
        records.addAll(traceWorkOrderRecords(tenantId, eventId, eventChainId, assetId, windowStart, windowEnd));

        return records;
    }

    private List<ImpactedRecordEntity> traceInspectionRecords(
            Long tenantId,
            Long eventId,
            String eventChainId,
            Long assetId,
            LocalDateTime windowStart,
            LocalDateTime windowEnd
    ) {
        List<ImpactedRecordEntity> records = new ArrayList<>();

        List<InspectionRecordEntity> inspectionRecords = inspectionRecordMapper.selectList(
                new LambdaQueryWrapper<InspectionRecordEntity>()
                        .eq(InspectionRecordEntity::getTenantId, tenantId)
                        .eq(InspectionRecordEntity::getDeleted, 0)
                        .ge(InspectionRecordEntity::getSubmittedAt, windowStart)
                        .le(InspectionRecordEntity::getSubmittedAt, windowEnd)
        );

        for (InspectionRecordEntity record : inspectionRecords) {
            ImpactedRecordEntity impacted = createImpactedRecord(
                    tenantId, eventId, eventChainId,
                    RECORD_TYPE_INSPECTION, record.getId(),
                    record.getResult()
            );
            records.add(impacted);
        }

        return records;
    }

    private List<ImpactedRecordEntity> traceWorkOrderRecords(
            Long tenantId,
            Long eventId,
            String eventChainId,
            Long assetId,
            LocalDateTime windowStart,
            LocalDateTime windowEnd
    ) {
        List<ImpactedRecordEntity> records = new ArrayList<>();

        List<WorkOrderEntity> workOrders = workOrderMapper.selectList(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getTenantId, tenantId)
                        .eq(WorkOrderEntity::getAssetId, assetId)
                        .eq(WorkOrderEntity::getDeleted, 0)
                        .ge(WorkOrderEntity::getCreatedAt, windowStart)
                        .le(WorkOrderEntity::getCreatedAt, windowEnd)
        );

        for (WorkOrderEntity workOrder : workOrders) {
            String recordType = determineWorkOrderType(workOrder);
            ImpactedRecordEntity impacted = createImpactedRecord(
                    tenantId, eventId, eventChainId,
                    recordType, workOrder.getId(),
                    workOrder.getStatus()
            );
            impacted.setOriginalStatus(workOrder.getStatus());
            records.add(impacted);
        }

        return records;
    }

    private String determineWorkOrderType(WorkOrderEntity workOrder) {
        if (workOrder.getTitle() != null) {
            String title = workOrder.getTitle().toUpperCase();
            if (title.contains("REPAIR") || title.contains("报修")) {
                return RECORD_TYPE_REPAIR;
            }
            if (title.contains("ACCEPT") || title.contains("验收")) {
                return RECORD_TYPE_ACCEPTANCE;
            }
            if (title.contains("QUALITY") || title.contains("质检")) {
                return RECORD_TYPE_QUALITY;
            }
            if (title.contains("CHECK") || title.contains("点检")) {
                return RECORD_TYPE_CHECK;
            }
        }
        return RECORD_TYPE_REPAIR;
    }

    private ImpactedRecordEntity createImpactedRecord(
            Long tenantId,
            Long eventId,
            String eventChainId,
            String recordType,
            Long recordId,
            String originalStatus
    ) {
        ImpactedRecordEntity record = new ImpactedRecordEntity();
        record.setTenantId(tenantId);
        record.setEventId(eventId);
        record.setEventChainId(eventChainId);
        record.setRecordType(recordType);
        record.setRecordId(recordId);
        record.setCredibilityFlag(CREDIBILITY_FLAG_QUESTIONABLE);
        record.setReviewStatus(REVIEW_STATUS_PENDING);
        record.setIsWorkOrderFrozen(0);
        record.setOriginalStatus(originalStatus);
        record.setDeleted(0);
        return record;
    }

    private void applyImpactedRecordActions(ImpactedRecordEntity record) {
        if (RECORD_TYPE_INSPECTION.equals(record.getRecordType())) {
            InspectionRecordEntity inspection = inspectionRecordMapper.selectById(record.getRecordId());
            if (inspection != null) {
                if ("DONE".equals(inspection.getResult()) || "COMPLETED".equals(inspection.getResult())) {
                    record.setReviewStatus(REVIEW_STATUS_PENDING);
                }
            }
        } else {
            WorkOrderEntity workOrder = workOrderMapper.selectById(record.getRecordId());
            if (workOrder != null) {
                if ("DONE".equals(workOrder.getStatus())) {
                    record.setReviewStatus(REVIEW_STATUS_PENDING);
                } else if (!"PENDING_ASSIGN".equals(workOrder.getStatus())) {
                    record.setIsWorkOrderFrozen(1);
                }
            }
        }
    }

    public List<MetrologyEventResponse> listActiveEvents() {
        AuthUser currentUser = SecurityUtils.currentUser();
        List<MetrologyAccuracyEventEntity> events = eventMapper.selectList(
                new LambdaQueryWrapper<MetrologyAccuracyEventEntity>()
                        .eq(MetrologyAccuracyEventEntity::getTenantId, currentUser.tenantId())
                        .eq(MetrologyAccuracyEventEntity::getStatus, EVENT_STATUS_ACTIVE)
                        .eq(MetrologyAccuracyEventEntity::getDeleted, 0)
                        .orderByDesc(MetrologyAccuracyEventEntity::getCreatedAt)
        );
        return events.stream().map(this::toEventResponse).toList();
    }

    public MetrologyEventSummary getEventSummary(Long eventId) {
        AuthUser currentUser = SecurityUtils.currentUser();
        MetrologyAccuracyEventEntity event = eventMapper.selectOne(
                new LambdaQueryWrapper<MetrologyAccuracyEventEntity>()
                        .eq(MetrologyAccuracyEventEntity::getId, eventId)
                        .eq(MetrologyAccuracyEventEntity::getTenantId, currentUser.tenantId())
                        .eq(MetrologyAccuracyEventEntity::getDeleted, 0)
                        .last("limit 1")
        );

        if (event == null) {
            throw new BusinessException("Event not found");
        }

        List<ImpactedRecordEntity> impactedRecords = impactedRecordMapper.selectList(
                new LambdaQueryWrapper<ImpactedRecordEntity>()
                        .eq(ImpactedRecordEntity::getEventId, eventId)
                        .eq(ImpactedRecordEntity::getTenantId, currentUser.tenantId())
                        .eq(ImpactedRecordEntity::getDeleted, 0)
        );

        Map<String, Long> typeCounts = impactedRecords.stream()
                .collect(Collectors.groupingBy(ImpactedRecordEntity::getRecordType, Collectors.counting()));

        return new MetrologyEventSummary(
                toEventResponse(event),
                impactedRecords.stream().map(this::toImpactedRecordResponse).toList(),
                typeCounts.getOrDefault(RECORD_TYPE_INSPECTION, 0L).intValue(),
                typeCounts.getOrDefault(RECORD_TYPE_CHECK, 0L).intValue(),
                typeCounts.getOrDefault(RECORD_TYPE_REPAIR, 0L).intValue(),
                typeCounts.getOrDefault(RECORD_TYPE_ACCEPTANCE, 0L).intValue(),
                typeCounts.getOrDefault(RECORD_TYPE_QUALITY, 0L).intValue()
        );
    }

    @Transactional
    public ImpactedRecordResponse resolveImpactedRecord(ResolveImpactedRecordRequest request) {
        AuthUser currentUser = SecurityUtils.currentUser();
        ImpactedRecordEntity record = impactedRecordMapper.selectOne(
                new LambdaQueryWrapper<ImpactedRecordEntity>()
                        .eq(ImpactedRecordEntity::getId, request.impactedRecordId())
                        .eq(ImpactedRecordEntity::getTenantId, currentUser.tenantId())
                        .eq(ImpactedRecordEntity::getDeleted, 0)
                        .last("limit 1")
        );

        if (record == null) {
            throw new BusinessException("Impacted record not found");
        }

        if (REVIEW_STATUS_APPROVED.equals(request.reviewStatus())) {
            record.setCredibilityFlag(CREDIBILITY_FLAG_NORMAL);
        } else if (REVIEW_STATUS_REJECTED.equals(request.reviewStatus())) {
            record.setCredibilityFlag(CREDIBILITY_FLAG_INVALID);
        }

        record.setReviewStatus(request.reviewStatus());
        record.setResolvedAt(LocalDateTime.now());
        record.setResolvedBy(currentUser.userId());
        record.setResolveRemark(request.resolveRemark());
        impactedRecordMapper.updateById(record);

        updateEventResolvedCount(record.getEventId());

        return toImpactedRecordResponse(record);
    }

    @Transactional
    public MetrologyEventResponse resolveEvent(ResolveEventRequest request) {
        AuthUser currentUser = SecurityUtils.currentUser();
        MetrologyAccuracyEventEntity event = eventMapper.selectOne(
                new LambdaQueryWrapper<MetrologyAccuracyEventEntity>()
                        .eq(MetrologyAccuracyEventEntity::getId, request.eventId())
                        .eq(MetrologyAccuracyEventEntity::getTenantId, currentUser.tenantId())
                        .eq(MetrologyAccuracyEventEntity::getDeleted, 0)
                        .last("limit 1")
        );

        if (event == null) {
            throw new BusinessException("Event not found");
        }

        List<ImpactedRecordEntity> pendingRecords = impactedRecordMapper.selectList(
                new LambdaQueryWrapper<ImpactedRecordEntity>()
                        .eq(ImpactedRecordEntity::getEventId, event.getId())
                        .eq(ImpactedRecordEntity::getReviewStatus, REVIEW_STATUS_PENDING)
                        .eq(ImpactedRecordEntity::getDeleted, 0)
        );

        if (!pendingRecords.isEmpty()) {
            throw new BusinessException("Cannot resolve event: " + pendingRecords.size() + " records still pending review");
        }

        event.setStatus(EVENT_STATUS_RESOLVED);
        event.setResolvedAt(LocalDateTime.now());
        event.setResolvedBy(currentUser.userId());
        if (request.remark() != null && !request.remark().isBlank()) {
            event.setRemark(request.remark());
        }
        eventMapper.updateById(event);

        return toEventResponse(event);
    }

    private void updateEventResolvedCount(Long eventId) {
        List<ImpactedRecordEntity> allRecords = impactedRecordMapper.selectList(
                new LambdaQueryWrapper<ImpactedRecordEntity>()
                        .eq(ImpactedRecordEntity::getEventId, eventId)
                        .eq(ImpactedRecordEntity::getDeleted, 0)
        );

        long resolvedCount = allRecords.stream()
                .filter(r -> REVIEW_STATUS_APPROVED.equals(r.getReviewStatus()) ||
                        REVIEW_STATUS_REJECTED.equals(r.getReviewStatus()))
                .count();

        MetrologyAccuracyEventEntity event = eventMapper.selectById(eventId);
        if (event != null) {
            event.setResolvedRecords((int) resolvedCount);
            eventMapper.updateById(event);
        }
    }

    public List<ImpactedRecordResponse> getImpactedRecordsByChainId(String eventChainId) {
        AuthUser currentUser = SecurityUtils.currentUser();
        List<ImpactedRecordEntity> records = impactedRecordMapper.selectList(
                new LambdaQueryWrapper<ImpactedRecordEntity>()
                        .eq(ImpactedRecordEntity::getEventChainId, eventChainId)
                        .eq(ImpactedRecordEntity::getTenantId, currentUser.tenantId())
                        .eq(ImpactedRecordEntity::getDeleted, 0)
                        .orderByAsc(ImpactedRecordEntity::getCreatedAt)
        );
        return records.stream().map(this::toImpactedRecordResponse).toList();
    }

    public List<MetrologyEventResponse> getAuditTrail(LocalDateTime startDate, LocalDateTime endDate) {
        AuthUser currentUser = SecurityUtils.currentUser();
        LambdaQueryWrapper<MetrologyAccuracyEventEntity> wrapper = new LambdaQueryWrapper<MetrologyAccuracyEventEntity>()
                .eq(MetrologyAccuracyEventEntity::getTenantId, currentUser.tenantId())
                .eq(MetrologyAccuracyEventEntity::getDeleted, 0)
                .orderByDesc(MetrologyAccuracyEventEntity::getCreatedAt);

        if (startDate != null) {
            wrapper.ge(MetrologyAccuracyEventEntity::getCreatedAt, startDate);
        }
        if (endDate != null) {
            wrapper.le(MetrologyAccuracyEventEntity::getCreatedAt, endDate);
        }

        List<MetrologyAccuracyEventEntity> events = eventMapper.selectList(wrapper);
        return events.stream().map(this::toEventResponse).toList();
    }

    private String generateEventChainId() {
        return "ME"
                + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())
                + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private MetrologyEventResponse toEventResponse(MetrologyAccuracyEventEntity entity) {
        return new MetrologyEventResponse(
                entity.getId(),
                entity.getEventChainId(),
                entity.getAssetId(),
                entity.getTriggerType(),
                entity.getTriggerReason(),
                entity.getTimeWindowStart(),
                entity.getTimeWindowEnd(),
                entity.getStatus(),
                entity.getTotalImpactedRecords(),
                entity.getResolvedRecords(),
                entity.getCreatedAt(),
                entity.getResolvedAt(),
                entity.getRemark()
        );
    }

    private ImpactedRecordResponse toImpactedRecordResponse(ImpactedRecordEntity entity) {
        return new ImpactedRecordResponse(
                entity.getId(),
                entity.getEventId(),
                entity.getEventChainId(),
                entity.getRecordType(),
                entity.getRecordId(),
                entity.getCredibilityFlag(),
                entity.getReviewStatus(),
                entity.getIsWorkOrderFrozen(),
                entity.getRecheckTaskId(),
                entity.getOriginalStatus(),
                entity.getResolvedAt(),
                entity.getResolveRemark(),
                entity.getCreatedAt()
        );
    }
}
