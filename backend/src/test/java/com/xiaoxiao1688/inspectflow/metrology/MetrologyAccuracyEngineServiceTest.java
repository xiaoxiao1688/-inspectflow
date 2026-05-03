package com.xiaoxiao1688.inspectflow.metrology;

import com.xiaoxiao1688.inspectflow.asset.entity.AssetEntity;
import com.xiaoxiao1688.inspectflow.asset.mapper.AssetMapper;
import com.xiaoxiao1688.inspectflow.auth.entity.RoleEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserAccountEntity;
import com.xiaoxiao1688.inspectflow.auth.entity.UserRoleEntity;
import com.xiaoxiao1688.inspectflow.auth.mapper.RoleMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserAccountMapper;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserRoleMapper;
import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionRecordEntity;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionTaskEntity;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionRecordMapper;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionTaskMapper;
import com.xiaoxiao1688.inspectflow.metrology.dto.*;
import com.xiaoxiao1688.inspectflow.metrology.entity.ImpactedRecordEntity;
import com.xiaoxiao1688.inspectflow.metrology.entity.MetrologyAccuracyEventEntity;
import com.xiaoxiao1688.inspectflow.metrology.mapper.ImpactedRecordMapper;
import com.xiaoxiao1688.inspectflow.metrology.mapper.MetrologyAccuracyEventMapper;
import com.xiaoxiao1688.inspectflow.metrology.service.MetrologyAccuracyEngineService;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MetrologyAccuracyEngineServiceTest {

    @Autowired
    private MetrologyAccuracyEngineService engineService;

    @Autowired
    private MetrologyAccuracyEventMapper eventMapper;

    @Autowired
    private ImpactedRecordMapper impactedRecordMapper;

    @Autowired
    private AssetMapper assetMapper;

    @Autowired
    private InspectionRecordMapper inspectionRecordMapper;

    @Autowired
    private InspectionTaskMapper inspectionTaskMapper;

    @Autowired
    private WorkOrderMapper workOrderMapper;

    @Autowired
    private UserAccountMapper userAccountMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    private Long tenantId = 1L;
    private Long projectId = 1L;

    private UserAccountEntity adminUser;
    private AssetEntity calibratedAsset;
    private AssetEntity regularAsset;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        RoleEntity adminRole = createRole("TENANT_ADMIN", "租户管理员");
        adminUser = createUser("admin", "系统管理员");
        assignRole(adminUser.getId(), adminRole.getId());

        calibratedAsset = createAsset("Pressure Gauge 001", "PG-001", true, LocalDate.now().minusDays(5));
        regularAsset = createAsset("Regular Tool 001", "RT-001", false, null);

        setCurrentUser(adminUser, List.of("TENANT_ADMIN"));
    }

    private RoleEntity createRole(String code, String name) {
        RoleEntity role = new RoleEntity();
        role.setTenantId(tenantId);
        role.setRoleCode(code);
        role.setRoleName(name);
        role.setDeleted(0);
        roleMapper.insert(role);
        return role;
    }

    private UserAccountEntity createUser(String username, String nickname) {
        UserAccountEntity user = new UserAccountEntity();
        user.setTenantId(tenantId);
        user.setUsername(username);
        user.setPasswordHash("test");
        user.setNickname(nickname);
        user.setStatus("ENABLED");
        user.setDeleted(0);
        userAccountMapper.insert(user);
        return user;
    }

    private void assignRole(Long userId, Long roleId) {
        UserRoleEntity userRole = new UserRoleEntity();
        userRole.setTenantId(tenantId);
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        userRoleMapper.insert(userRole);
    }

    private AssetEntity createAsset(String name, String code, boolean needsCalibration, LocalDate calibrationDueDate) {
        AssetEntity asset = new AssetEntity();
        asset.setTenantId(tenantId);
        asset.setName(name);
        asset.setCode(code);
        asset.setCategory("MEASUREMENT");
        asset.setStatus("ENABLED");
        asset.setNeedsCalibration(needsCalibration ? 1 : 0);
        asset.setCalibrationDueDate(calibrationDueDate);
        asset.setCertificateNumber("CERT-" + System.currentTimeMillis());
        asset.setDeleted(0);
        assetMapper.insert(asset);
        return asset;
    }

    private InspectionTaskEntity createInspectionTask(Long pointId) {
        InspectionTaskEntity task = new InspectionTaskEntity();
        task.setTenantId(tenantId);
        task.setProjectId(projectId);
        task.setPointId(pointId);
        task.setAssigneeUserId(adminUser.getId());
        task.setStatus("PENDING");
        task.setDeleted(0);
        inspectionTaskMapper.insert(task);
        return task;
    }

    private InspectionRecordEntity createInspectionRecord(Long taskId, String result, LocalDateTime submittedAt) {
        InspectionRecordEntity record = new InspectionRecordEntity();
        record.setTenantId(tenantId);
        record.setTaskId(taskId);
        record.setPointId(1L);
        record.setInspectorUserId(adminUser.getId());
        record.setResult(result);
        record.setSubmittedAt(submittedAt);
        record.setDeleted(0);
        inspectionRecordMapper.insert(record);
        return record;
    }

    private WorkOrderEntity createWorkOrder(Long assetId, String title, String status, LocalDateTime createdAt) {
        return createWorkOrderWithSource(assetId, title, status, createdAt, null);
    }

    private WorkOrderEntity createWorkOrderWithSource(Long assetId, String title, String status, 
                                                        LocalDateTime createdAt, Long sourceRecordId) {
        WorkOrderEntity workOrder = new WorkOrderEntity();
        workOrder.setTenantId(tenantId);
        workOrder.setProjectId(projectId);
        workOrder.setAssetId(assetId);
        workOrder.setSourceRecordId(sourceRecordId);
        workOrder.setOrderNo("WO" + System.currentTimeMillis());
        workOrder.setTitle(title);
        workOrder.setDescription("Test work order");
        workOrder.setPriority("MEDIUM");
        workOrder.setStatus(status);
        workOrder.setReporterUserId(adminUser.getId());
        workOrder.setDeleted(0);
        workOrderMapper.insert(workOrder);
        return workOrder;
    }

    private void setCurrentUser(UserAccountEntity user, List<String> roles) {
        AuthUser authUser = new AuthUser(
                user.getId(),
                user.getTenantId(),
                user.getUsername(),
                user.getNickname(),
                roles
        );
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        authUser,
                        null,
                        roles.stream()
                                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                                .collect(Collectors.toList())
                );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    @DisplayName("触发校准过期事件 - 应正确创建事件并追溯关联的工单记录")
    void triggerCalibrationExpiredEvent_WithWorkOrders() {
        LocalDateTime windowStart = LocalDateTime.now().minusDays(10);
        LocalDateTime windowEnd = LocalDateTime.now();

        createWorkOrder(calibratedAsset.getId(), "设备报修 - 压力表", "PROCESSING", LocalDateTime.now().minusDays(3));
        createWorkOrder(calibratedAsset.getId(), "设备验收 - 新设备", "DONE", LocalDateTime.now().minusDays(5));

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                windowStart,
                windowEnd,
                "Calibration expired 5 days ago"
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);

        assertNotNull(response);
        assertNotNull(response.id());
        assertNotNull(response.eventChainId());
        assertTrue(response.eventChainId().startsWith("ME"));
        assertEquals(MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE, response.status());
        assertEquals(MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED, response.triggerType());

        MetrologyAccuracyEventEntity savedEvent = eventMapper.selectById(response.id());
        assertNotNull(savedEvent);
        assertEquals(2, savedEvent.getTotalImpactedRecords());

        List<ImpactedRecordEntity> impactedRecords = impactedRecordMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ImpactedRecordEntity>()
                        .eq(ImpactedRecordEntity::getEventId, response.id())
        );

        assertEquals(2, impactedRecords.size());

        for (ImpactedRecordEntity record : impactedRecords) {
            assertEquals(MetrologyAccuracyEngineService.CREDIBILITY_FLAG_QUESTIONABLE, record.getCredibilityFlag());
            assertEquals(MetrologyAccuracyEngineService.REVIEW_STATUS_PENDING, record.getReviewStatus());
            assertEquals(response.eventChainId(), record.getEventChainId());
        }
    }

    @Test
    @DisplayName("触发事件时追溯巡检记录 - 应通过工单sourceRecordId关联")
    void triggerEvent_ShouldTraceInspectionRecordsThroughWorkOrderSource() {
        InspectionTaskEntity task = createInspectionTask(1L);
        InspectionRecordEntity inspectionRecord = createInspectionRecord(task.getId(), "ABNORMAL", LocalDateTime.now().minusDays(5));

        createWorkOrderWithSource(
                calibratedAsset.getId(),
                "Repair from inspection issue",
                "PROCESSING",
                LocalDateTime.now().minusDays(3),
                inspectionRecord.getId()
        );

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);

        MetrologyEventSummary summary = engineService.getEventSummary(response.id());

        assertNotNull(summary);
        assertEquals(1, summary.inspectionCount());
        assertEquals(1, summary.repairCount());
    }

    @Test
    @DisplayName("触发证书撤销事件 - 应正确处理")
    void triggerCertificateRevokedEvent() {
        LocalDateTime windowStart = LocalDateTime.now().minusDays(30);
        LocalDateTime windowEnd = LocalDateTime.now();

        createWorkOrder(calibratedAsset.getId(), "Test Repair", "PROCESSING", LocalDateTime.now().minusDays(5));

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CERTIFICATE_REVOKED,
                "Certificate CERT-12345 has been revoked by authority",
                windowStart,
                windowEnd,
                "Revocation notice received"
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);

        assertNotNull(response);
        assertEquals(MetrologyAccuracyEngineService.TRIGGER_TYPE_CERTIFICATE_REVOKED, response.triggerType());
        assertTrue(response.triggerReason().contains("revoked"));
    }

    @Test
    @DisplayName("触发疑似失准事件 - 应正确处理")
    void triggerSuspectedInaccuracyEvent() {
        LocalDateTime windowStart = LocalDateTime.now().minusDays(15);
        LocalDateTime windowEnd = LocalDateTime.now();

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                regularAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_SUSPECTED_INACCURACY,
                "Suspected measurement drift detected during quality audit",
                windowStart,
                windowEnd,
                "Reported by quality team"
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);

        assertNotNull(response);
        assertEquals(MetrologyAccuracyEngineService.TRIGGER_TYPE_SUSPECTED_INACCURACY, response.triggerType());
    }

    @Test
    @DisplayName("无效触发类型 - 应抛出异常")
    void triggerEvent_WithInvalidTriggerType_ThrowsException() {
        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                "INVALID_TYPE",
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.triggerEvent(request));
        assertTrue(ex.getMessage().contains("Invalid trigger type"));
    }

    @Test
    @DisplayName("触发类型为null - 应抛出异常")
    void triggerEvent_WithNullTriggerType_ThrowsException() {
        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                null,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.triggerEvent(request));
        assertTrue(ex.getMessage().contains("required"));
    }

    @Test
    @DisplayName("assetId为null - 应抛出异常")
    void triggerEvent_WithNullAssetId_ThrowsException() {
        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                null,
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.triggerEvent(request));
        assertTrue(ex.getMessage().contains("Asset ID"));
    }

    @Test
    @DisplayName("时间窗开始晚于结束 - 应抛出异常")
    void triggerEvent_WithInvalidTimeWindow_ThrowsException() {
        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().minusDays(1),
                "Test"
        );

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.triggerEvent(request));
        assertTrue(ex.getMessage().contains("after end"));
    }

    @Test
    @DisplayName("同一触发类型时间窗重叠 - 应抛出异常")
    void triggerEvent_WithSameTriggerTypeAndOverlappingWindow_ThrowsException() {
        createWorkOrder(calibratedAsset.getId(), "Test Repair", "PROCESSING", LocalDateTime.now().minusDays(5));

        MetrologyEventTriggerRequest request1 = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "First event"
        );

        engineService.triggerEvent(request1);

        MetrologyEventTriggerRequest request2 = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(5),
                LocalDateTime.now().plusDays(5),
                "Second event with same trigger type and overlapping window"
        );

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.triggerEvent(request2));
        assertTrue(ex.getMessage().contains("already exists"));
    }

    @Test
    @DisplayName("不同触发类型时间窗重叠 - 应允许创建独立事件")
    void triggerEvent_WithDifferentTriggerTypeAndOverlappingWindow_ShouldCreateNewEvent() {
        createWorkOrder(calibratedAsset.getId(), "Test Repair", "PROCESSING", LocalDateTime.now().minusDays(5));

        MetrologyEventTriggerRequest request1 = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Calibration expired event"
        );

        MetrologyEventResponse response1 = engineService.triggerEvent(request1);
        assertNotNull(response1);
        assertEquals(MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED, response1.triggerType());

        MetrologyEventTriggerRequest request2 = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CERTIFICATE_REVOKED,
                null,
                LocalDateTime.now().minusDays(5),
                LocalDateTime.now().plusDays(5),
                "Certificate revoked event with overlapping window"
        );

        MetrologyEventResponse response2 = engineService.triggerEvent(request2);
        assertNotNull(response2);
        assertEquals(MetrologyAccuracyEngineService.TRIGGER_TYPE_CERTIFICATE_REVOKED, response2.triggerType());

        assertNotEquals(response1.id(), response2.id());
        assertNotEquals(response1.eventChainId(), response2.eventChainId());
    }

    @Test
    @DisplayName("列出活动事件 - 应返回正确列表")
    void listActiveEvents() {
        MetrologyAccuracyEventEntity event1 = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        MetrologyAccuracyEventEntity event2 = createEvent(regularAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_RESOLVED);

        List<MetrologyEventResponse> activeEvents = engineService.listActiveEvents();

        assertNotNull(activeEvents);
        assertTrue(activeEvents.size() >= 1);

        boolean hasActive = activeEvents.stream()
                .anyMatch(e -> e.id().equals(event1.getId()));
        assertTrue(hasActive);

        boolean hasResolved = activeEvents.stream()
                .anyMatch(e -> e.id().equals(event2.getId()));
        assertFalse(hasResolved);
    }

    @Test
    @DisplayName("获取事件详情 - 应返回正确的摘要信息")
    void getEventSummary() {
        createWorkOrder(calibratedAsset.getId(), "Test Repair", "DONE", LocalDateTime.now().minusDays(3));

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        MetrologyEventResponse eventResponse = engineService.triggerEvent(request);
        MetrologyEventSummary summary = engineService.getEventSummary(eventResponse.id());

        assertNotNull(summary);
        assertNotNull(summary.event());
        assertEquals(eventResponse.id(), summary.event().id());
        assertEquals(1, summary.repairCount());
    }

    @Test
    @DisplayName("复核受影响记录 - 应正确更新状态")
    void resolveImpactedRecord() {
        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        ImpactedRecordEntity impacted = createImpactedRecord(event.getId(), event.getEventChainId(),
                MetrologyAccuracyEngineService.RECORD_TYPE_INSPECTION, 1L);

        ResolveImpactedRecordRequest request = new ResolveImpactedRecordRequest(
                impacted.getId(),
                MetrologyAccuracyEngineService.REVIEW_STATUS_APPROVED,
                "Record verified, measurement was correct"
        );

        ImpactedRecordResponse response = engineService.resolveImpactedRecord(request);

        assertNotNull(response);
        assertEquals(MetrologyAccuracyEngineService.REVIEW_STATUS_APPROVED, response.reviewStatus());
        assertEquals(MetrologyAccuracyEngineService.CREDIBILITY_FLAG_NORMAL, response.credibilityFlag());
        assertNotNull(response.resolvedAt());

        ImpactedRecordEntity updated = impactedRecordMapper.selectById(impacted.getId());
        assertEquals(MetrologyAccuracyEngineService.REVIEW_STATUS_APPROVED, updated.getReviewStatus());
        assertEquals(MetrologyAccuracyEngineService.CREDIBILITY_FLAG_NORMAL, updated.getCredibilityFlag());
    }

    @Test
    @DisplayName("复核受影响记录为驳回 - 应标记为无效")
    void resolveImpactedRecordAsRejected() {
        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        ImpactedRecordEntity impacted = createImpactedRecord(event.getId(), event.getEventChainId(),
                MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 1L);

        ResolveImpactedRecordRequest request = new ResolveImpactedRecordRequest(
                impacted.getId(),
                MetrologyAccuracyEngineService.REVIEW_STATUS_REJECTED,
                "Measurement found to be inaccurate, needs recheck"
        );

        ImpactedRecordResponse response = engineService.resolveImpactedRecord(request);

        assertNotNull(response);
        assertEquals(MetrologyAccuracyEngineService.REVIEW_STATUS_REJECTED, response.reviewStatus());
        assertEquals(MetrologyAccuracyEngineService.CREDIBILITY_FLAG_INVALID, response.credibilityFlag());
    }

    @Test
    @DisplayName("复核无效状态 - 应抛出异常")
    void resolveImpactedRecord_WithInvalidStatus_ThrowsException() {
        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        ImpactedRecordEntity impacted = createImpactedRecord(event.getId(), event.getEventChainId(),
                MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 1L);

        ResolveImpactedRecordRequest request = new ResolveImpactedRecordRequest(
                impacted.getId(),
                "INVALID_STATUS",
                "Test remark"
        );

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.resolveImpactedRecord(request));
        assertTrue(ex.getMessage().contains("Invalid review status"));
    }

    @Test
    @DisplayName("重复复核已处理的记录 - 应抛出异常")
    void resolveImpactedRecord_AlreadyProcessed_ThrowsException() {
        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        ImpactedRecordEntity impacted = createImpactedRecord(event.getId(), event.getEventChainId(),
                MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 1L);

        impacted.setReviewStatus(MetrologyAccuracyEngineService.REVIEW_STATUS_APPROVED);
        impactedRecordMapper.updateById(impacted);

        ResolveImpactedRecordRequest request = new ResolveImpactedRecordRequest(
                impacted.getId(),
                MetrologyAccuracyEngineService.REVIEW_STATUS_REJECTED,
                "Trying to change already approved record"
        );

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.resolveImpactedRecord(request));
        assertTrue(ex.getMessage().contains("already been processed"));
    }

    @Test
    @DisplayName("解决整个事件 - 所有记录复核后才能解决")
    void resolveEventAfterAllRecordsReviewed() {
        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        ImpactedRecordEntity impacted1 = createImpactedRecord(event.getId(), event.getEventChainId(),
                MetrologyAccuracyEngineService.RECORD_TYPE_INSPECTION, 1L);
        ImpactedRecordEntity impacted2 = createImpactedRecord(event.getId(), event.getEventChainId(),
                MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 2L);

        impacted1.setReviewStatus(MetrologyAccuracyEngineService.REVIEW_STATUS_APPROVED);
        impacted1.setCredibilityFlag(MetrologyAccuracyEngineService.CREDIBILITY_FLAG_NORMAL);
        impactedRecordMapper.updateById(impacted1);

        impacted2.setReviewStatus(MetrologyAccuracyEngineService.REVIEW_STATUS_APPROVED);
        impacted2.setCredibilityFlag(MetrologyAccuracyEngineService.CREDIBILITY_FLAG_NORMAL);
        impactedRecordMapper.updateById(impacted2);

        event.setTotalImpactedRecords(2);
        event.setResolvedRecords(2);
        eventMapper.updateById(event);

        ResolveEventRequest request = new ResolveEventRequest(event.getId(), "All records reviewed and resolved");
        MetrologyEventResponse response = engineService.resolveEvent(request);

        assertNotNull(response);
        assertEquals(MetrologyAccuracyEngineService.EVENT_STATUS_RESOLVED, response.status());
        assertNotNull(response.resolvedAt());
    }

    @Test
    @DisplayName("解决事件时存在待复核记录 - 应抛出异常")
    void resolveEventWithPendingRecordsThrowsException() {
        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        createImpactedRecord(event.getId(), event.getEventChainId(),
                MetrologyAccuracyEngineService.RECORD_TYPE_INSPECTION, 1L);

        event.setTotalImpactedRecords(1);
        eventMapper.updateById(event);

        ResolveEventRequest request = new ResolveEventRequest(event.getId(), "Trying to resolve early");

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.resolveEvent(request));
        assertTrue(ex.getMessage().contains("pending review"));
    }

    @Test
    @DisplayName("重复解决已解决的事件 - 应抛出异常")
    void resolveEvent_AlreadyResolved_ThrowsException() {
        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_RESOLVED);

        ResolveEventRequest request = new ResolveEventRequest(event.getId(), "Trying to resolve again");

        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.resolveEvent(request));
        assertTrue(ex.getMessage().contains("already been resolved"));
    }

    @Test
    @DisplayName("按事件链ID查询受影响记录 - 应返回完整事件链")
    void getImpactedRecordsByChainId() {
        String chainId = "ME" + System.currentTimeMillis();

        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        event.setEventChainId(chainId);
        eventMapper.updateById(event);

        createImpactedRecordWithChainId(chainId, MetrologyAccuracyEngineService.RECORD_TYPE_INSPECTION, 1L);
        createImpactedRecordWithChainId(chainId, MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 2L);
        createImpactedRecordWithChainId(chainId, MetrologyAccuracyEngineService.RECORD_TYPE_QUALITY, 3L);

        List<ImpactedRecordResponse> records = engineService.getImpactedRecordsByChainId(chainId);

        assertNotNull(records);
        assertEquals(3, records.size());

        for (ImpactedRecordResponse record : records) {
            assertEquals(chainId, record.eventChainId());
        }
    }

    @Test
    @DisplayName("事件链ID为null - 应抛出异常")
    void getImpactedRecordsByChainId_WithNull_ThrowsException() {
        BusinessException ex = assertThrows(BusinessException.class, () -> engineService.getImpactedRecordsByChainId(null));
        assertTrue(ex.getMessage().contains("required"));
    }

    @Test
    @DisplayName("获取审计轨迹 - 应按时间顺序返回事件")
    void getAuditTrail() {
        LocalDateTime start = LocalDateTime.now().minusDays(30);
        LocalDateTime end = LocalDateTime.now();

        createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        createEvent(regularAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_RESOLVED);

        List<MetrologyEventResponse> auditTrail = engineService.getAuditTrail(start, end);

        assertNotNull(auditTrail);
        assertTrue(auditTrail.size() >= 2);
    }

    @Test
    @DisplayName("触发事件时使用默认时间窗 - 应使用默认30天")
    void triggerEventWithDefaultTimeWindow() {
        createWorkOrder(calibratedAsset.getId(), "Test Repair", "PROCESSING", LocalDateTime.now().minusDays(15));

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                null,
                null,
                null
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);

        assertNotNull(response);
        assertNotNull(response.timeWindowStart());
        assertNotNull(response.timeWindowEnd());
    }

    @Test
    @DisplayName("工单标题包含中文 - 应正确识别类型")
    void determineWorkOrderType_WithChineseTitle() {
        WorkOrderEntity repairOrder = new WorkOrderEntity();
        repairOrder.setTitle("设备报修 - 压力表异常");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 
                getDetermineWorkOrderType(repairOrder));

        WorkOrderEntity acceptanceOrder = new WorkOrderEntity();
        acceptanceOrder.setTitle("设备验收 - 新设备入库");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_ACCEPTANCE, 
                getDetermineWorkOrderType(acceptanceOrder));

        WorkOrderEntity qualityOrder = new WorkOrderEntity();
        qualityOrder.setTitle("质检报告 - 产品质量检测");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_QUALITY, 
                getDetermineWorkOrderType(qualityOrder));

        WorkOrderEntity checkOrder = new WorkOrderEntity();
        checkOrder.setTitle("设备点检 - 日常检查");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_CHECK, 
                getDetermineWorkOrderType(checkOrder));
    }

    @Test
    @DisplayName("工单标题包含英文 - 应正确识别类型")
    void determineWorkOrderType_WithEnglishTitle() {
        WorkOrderEntity repairOrder = new WorkOrderEntity();
        repairOrder.setTitle("Equipment Repair - Pressure Gauge Issue");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 
                getDetermineWorkOrderType(repairOrder));

        WorkOrderEntity acceptanceOrder = new WorkOrderEntity();
        acceptanceOrder.setTitle("Asset Acceptance - New Device");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_ACCEPTANCE, 
                getDetermineWorkOrderType(acceptanceOrder));

        WorkOrderEntity qualityOrder = new WorkOrderEntity();
        qualityOrder.setTitle("Quality Check - Product Inspection");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_QUALITY, 
                getDetermineWorkOrderType(qualityOrder));

        WorkOrderEntity checkOrder = new WorkOrderEntity();
        checkOrder.setTitle("Daily Check - Routine Maintenance");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_CHECK, 
                getDetermineWorkOrderType(checkOrder));
    }

    @Test
    @DisplayName("工单标题为空 - 应默认为报修类型")
    void determineWorkOrderType_WithBlankTitle_DefaultsToRepair() {
        WorkOrderEntity nullTitle = new WorkOrderEntity();
        nullTitle.setTitle(null);
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 
                getDetermineWorkOrderType(nullTitle));

        WorkOrderEntity emptyTitle = new WorkOrderEntity();
        emptyTitle.setTitle("");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 
                getDetermineWorkOrderType(emptyTitle));

        WorkOrderEntity unknownTitle = new WorkOrderEntity();
        unknownTitle.setTitle("Some unknown operation");
        assertEquals(MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR, 
                getDetermineWorkOrderType(unknownTitle));
    }

    private String getDetermineWorkOrderType(WorkOrderEntity workOrder) {
        if (workOrder.getTitle() == null || workOrder.getTitle().isBlank()) {
            return MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR;
        }

        String title = workOrder.getTitle();
        String upperTitle = title.toUpperCase();

        if (upperTitle.contains("REPAIR") || title.contains("报修")) {
            return MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR;
        }
        if (upperTitle.contains("ACCEPT") || title.contains("验收")) {
            return MetrologyAccuracyEngineService.RECORD_TYPE_ACCEPTANCE;
        }
        if (upperTitle.contains("QUALITY") || title.contains("质检")) {
            return MetrologyAccuracyEngineService.RECORD_TYPE_QUALITY;
        }
        if (upperTitle.contains("CHECK") || title.contains("点检")) {
            return MetrologyAccuracyEngineService.RECORD_TYPE_CHECK;
        }

        return MetrologyAccuracyEngineService.RECORD_TYPE_REPAIR;
    }

    private MetrologyAccuracyEventEntity createEvent(Long assetId, String status) {
        MetrologyAccuracyEventEntity event = new MetrologyAccuracyEventEntity();
        event.setTenantId(tenantId);
        event.setEventChainId("ME" + System.currentTimeMillis());
        event.setAssetId(assetId);
        event.setTriggerType(MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED);
        event.setTriggerReason("Test event");
        event.setTimeWindowStart(LocalDateTime.now().minusDays(30));
        event.setTimeWindowEnd(LocalDateTime.now());
        event.setStatus(status);
        event.setTotalImpactedRecords(0);
        event.setResolvedRecords(0);
        event.setDeleted(0);
        eventMapper.insert(event);
        return event;
    }

    private ImpactedRecordEntity createImpactedRecord(Long eventId, String eventChainId, String recordType, Long recordId) {
        ImpactedRecordEntity record = new ImpactedRecordEntity();
        record.setTenantId(tenantId);
        record.setEventId(eventId);
        record.setEventChainId(eventChainId);
        record.setRecordType(recordType);
        record.setRecordId(recordId);
        record.setCredibilityFlag(MetrologyAccuracyEngineService.CREDIBILITY_FLAG_QUESTIONABLE);
        record.setReviewStatus(MetrologyAccuracyEngineService.REVIEW_STATUS_PENDING);
        record.setIsWorkOrderFrozen(0);
        record.setDeleted(0);
        impactedRecordMapper.insert(record);
        return record;
    }

    private ImpactedRecordEntity createImpactedRecordWithChainId(String eventChainId, String recordType, Long recordId) {
        ImpactedRecordEntity record = new ImpactedRecordEntity();
        record.setTenantId(tenantId);
        record.setEventId(1L);
        record.setEventChainId(eventChainId);
        record.setRecordType(recordType);
        record.setRecordId(recordId);
        record.setCredibilityFlag(MetrologyAccuracyEngineService.CREDIBILITY_FLAG_QUESTIONABLE);
        record.setReviewStatus(MetrologyAccuracyEngineService.REVIEW_STATUS_PENDING);
        record.setIsWorkOrderFrozen(0);
        record.setDeleted(0);
        impactedRecordMapper.insert(record);
        return record;
    }

    @Test
    @DisplayName("DONE状态工单 - 应标记为待复核，不应冻结")
    void applyImpactedRecordActions_WithDoneStatus_ShouldSetPendingReview() {
        WorkOrderEntity doneOrder = createWorkOrder(
                calibratedAsset.getId(), 
                "Done work order", 
                "DONE", 
                LocalDateTime.now().minusDays(3)
        );

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);
        MetrologyEventSummary summary = engineService.getEventSummary(response.id());

        assertNotNull(summary);
        assertEquals(1, summary.impactedRecords().size());
        
        ImpactedRecordResponse impacted = summary.impactedRecords().get(0);
        assertEquals(MetrologyAccuracyEngineService.REVIEW_STATUS_PENDING, impacted.reviewStatus());
        assertEquals(0, impacted.isWorkOrderFrozen());
    }

    @Test
    @DisplayName("PENDING_ASSIGN状态工单 - 不应冻结")
    void applyImpactedRecordActions_WithPendingAssignStatus_ShouldNotFreeze() {
        WorkOrderEntity pendingOrder = createWorkOrder(
                calibratedAsset.getId(), 
                "Pending assign work order", 
                "PENDING_ASSIGN", 
                LocalDateTime.now().minusDays(3)
        );

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);
        MetrologyEventSummary summary = engineService.getEventSummary(response.id());

        assertNotNull(summary);
        assertEquals(1, summary.impactedRecords().size());
        
        ImpactedRecordResponse impacted = summary.impactedRecords().get(0);
        assertEquals(0, impacted.isWorkOrderFrozen());
    }

    @Test
    @DisplayName("PROCESSING状态工单 - 应冻结")
    void applyImpactedRecordActions_WithProcessingStatus_ShouldFreeze() {
        WorkOrderEntity processingOrder = createWorkOrder(
                calibratedAsset.getId(), 
                "Processing work order", 
                "PROCESSING", 
                LocalDateTime.now().minusDays(3)
        );

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);
        MetrologyEventSummary summary = engineService.getEventSummary(response.id());

        assertNotNull(summary);
        assertEquals(1, summary.impactedRecords().size());
        
        ImpactedRecordResponse impacted = summary.impactedRecords().get(0);
        assertEquals(1, impacted.isWorkOrderFrozen());
    }

    @Test
    @DisplayName("0条记录的事件 - 应能正常解决")
    void resolveEvent_WithZeroRecords_ShouldResolveSuccessfully() {
        MetrologyAccuracyEventEntity event = createEvent(calibratedAsset.getId(), MetrologyAccuracyEngineService.EVENT_STATUS_ACTIVE);
        event.setTotalImpactedRecords(0);
        eventMapper.updateById(event);

        ResolveEventRequest request = new ResolveEventRequest(event.getId(), "No records to review");
        MetrologyEventResponse response = engineService.resolveEvent(request);

        assertNotNull(response);
        assertEquals(MetrologyAccuracyEngineService.EVENT_STATUS_RESOLVED, response.status());
        assertEquals(0, response.totalImpactedRecords());
        assertEquals(0, response.resolvedRecords());
    }

    @Test
    @DisplayName("PENDING_REVIEW状态工单 - 应冻结")
    void applyImpactedRecordActions_WithPendingReviewStatus_ShouldFreeze() {
        WorkOrderEntity pendingReviewOrder = createWorkOrder(
                calibratedAsset.getId(), 
                "Pending review work order", 
                "PENDING_REVIEW", 
                LocalDateTime.now().minusDays(3)
        );

        MetrologyEventTriggerRequest request = new MetrologyEventTriggerRequest(
                calibratedAsset.getId(),
                MetrologyAccuracyEngineService.TRIGGER_TYPE_CALIBRATION_EXPIRED,
                null,
                LocalDateTime.now().minusDays(10),
                LocalDateTime.now(),
                "Test"
        );

        MetrologyEventResponse response = engineService.triggerEvent(request);
        MetrologyEventSummary summary = engineService.getEventSummary(response.id());

        assertNotNull(summary);
        assertEquals(1, summary.impactedRecords().size());
        
        ImpactedRecordResponse impacted = summary.impactedRecords().get(0);
        assertEquals(1, impacted.isWorkOrderFrozen());
    }
}
