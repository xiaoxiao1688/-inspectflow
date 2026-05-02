package com.xiaoxiao1688.inspectflow.workorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiaoxiao1688.inspectflow.auth.entity.UserAccountEntity;
import com.xiaoxiao1688.inspectflow.auth.mapper.UserAccountMapper;
import com.xiaoxiao1688.inspectflow.auth.model.AuthUser;
import com.xiaoxiao1688.inspectflow.common.security.SecurityUtils;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionRecordEntity;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionTaskEntity;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderActionRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderAssignRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderCreateRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderDetail;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderLogResponse;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderReviewRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderSummary;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderLogEntity;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderCommentCreateRequest;
import com.xiaoxiao1688.inspectflow.workorder.dto.WorkOrderCommentResponse;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderCommentEntity;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderCommentMapper;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderLogMapper;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WorkOrderService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 20;
    private static final int MIN_SIZE = 1;
    private static final int MAX_SIZE = 100;

    private final WorkOrderMapper workOrderMapper;
    private final WorkOrderLogMapper workOrderLogMapper;
    private final WorkOrderCommentMapper workOrderCommentMapper;
    private final UserAccountMapper userAccountMapper;

    public WorkOrderService(
            WorkOrderMapper workOrderMapper,
            WorkOrderLogMapper workOrderLogMapper,
            WorkOrderCommentMapper workOrderCommentMapper,
            UserAccountMapper userAccountMapper
    ) {
        this.workOrderMapper = workOrderMapper;
        this.workOrderLogMapper = workOrderLogMapper;
        this.workOrderCommentMapper = workOrderCommentMapper;
        this.userAccountMapper = userAccountMapper;
    }

    @Transactional
    public WorkOrderDetail create(WorkOrderCreateRequest request) {
        AuthUser currentUser = SecurityUtils.currentUser();
        WorkOrderEntity entity = new WorkOrderEntity();
        entity.setTenantId(currentUser.tenantId());
        entity.setProjectId(1L);
        entity.setAssetId(request.assetId());
        entity.setSourceRecordId(request.sourceRecordId());
        entity.setOrderNo(generateOrderNo());
        entity.setTitle(request.title());
        entity.setDescription(request.description());
        entity.setPriority(request.priority());
        entity.setStatus("PENDING_ASSIGN");
        entity.setReporterUserId(currentUser.userId());
        entity.setDeleted(0);
        workOrderMapper.insert(entity);
        appendLog(entity, "CREATE", null, entity.getStatus(), "manual create");
        return toDetail(entity);
    }

    @Transactional
    public WorkOrderEntity createFromInspection(InspectionRecordEntity record, InspectionTaskEntity task) {
        WorkOrderEntity entity = new WorkOrderEntity();
        entity.setTenantId(record.getTenantId());
        entity.setProjectId(task.getProjectId());
        entity.setAssetId(null);
        entity.setSourceRecordId(record.getId());
        entity.setOrderNo(generateOrderNo());
        entity.setTitle("Inspection issue - point " + task.getPointId());
        entity.setDescription(record.getRemark());
        entity.setPriority("HIGH");
        entity.setStatus("PENDING_PROCESS");
        entity.setReporterUserId(record.getInspectorUserId());
        entity.setAssigneeUserId(task.getAssigneeUserId());
        entity.setDeleted(0);
        workOrderMapper.insert(entity);
        appendLog(entity, "AUTO_CREATE", null, entity.getStatus(), "auto created from inspection");
        return entity;
    }

    public List<WorkOrderSummary> list(String status, String keyword) {
        AuthUser currentUser = SecurityUtils.currentUser();
        LambdaQueryWrapper<WorkOrderEntity> wrapper = scopedQuery(currentUser)
                .eq(status != null && !status.isBlank(), WorkOrderEntity::getStatus, status)
                .and(keyword != null && !keyword.isBlank(), query -> query
                        .like(WorkOrderEntity::getTitle, keyword)
                        .or()
                        .like(WorkOrderEntity::getOrderNo, keyword))
                .orderByDesc(WorkOrderEntity::getCreatedAt)
                .last("limit 100");

        return workOrderMapper.selectList(wrapper).stream()
                .map(this::toSummary)
                .toList();
    }

    public WorkOrderDetail detail(Long id) {
        return toDetail(getRequired(id, SecurityUtils.currentUser()));
    }

    public Page<WorkOrderLogResponse> listLogs(Long id, int page, int size) {
        if (page < 1) {
            throw new BusinessException(4001, "page must be >= 1");
        }
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new BusinessException(4002, "size must be between " + MIN_SIZE + " and " + MAX_SIZE);
        }

        WorkOrderEntity workOrder = getRequired(id, SecurityUtils.currentUser());

        Page<WorkOrderLogEntity> logPage = new Page<>(page, size);
        LambdaQueryWrapper<WorkOrderLogEntity> wrapper = new LambdaQueryWrapper<WorkOrderLogEntity>()
                .eq(WorkOrderLogEntity::getWorkOrderId, workOrder.getId())
                .eq(WorkOrderLogEntity::getTenantId, workOrder.getTenantId())
                .orderByAsc(WorkOrderLogEntity::getCreatedAt);

        workOrderLogMapper.selectPage(logPage, wrapper);

        Map<Long, UserAccountEntity> userMap = Map.of();
        if (!logPage.getRecords().isEmpty()) {
            Set<Long> operatorIds = logPage.getRecords().stream()
                    .map(WorkOrderLogEntity::getOperatorUserId)
                    .filter(userId -> userId != null)
                    .collect(Collectors.toSet());
            if (!operatorIds.isEmpty()) {
                List<UserAccountEntity> users = userAccountMapper.selectBatchIds(operatorIds);
                userMap = users.stream()
                        .collect(Collectors.toMap(UserAccountEntity::getId, Function.identity()));
            }
        }

        List<WorkOrderLogResponse> records = logPage.getRecords().stream()
                .map(log -> toLogResponse(log, userMap))
                .toList();

        Page<WorkOrderLogResponse> result = new Page<>();
        result.setCurrent(logPage.getCurrent());
        result.setSize(logPage.getSize());
        result.setTotal(logPage.getTotal());
        result.setRecords(records);
        return result;
    }

    @Transactional
    public WorkOrderDetail assign(Long id, WorkOrderAssignRequest request) {
        WorkOrderEntity entity = getRequired(id, SecurityUtils.currentUser());
        assertStatus(entity, "PENDING_ASSIGN");
        String fromStatus = entity.getStatus();
        entity.setAssigneeUserId(request.assigneeUserId());
        entity.setStatus("PENDING_PROCESS");
        workOrderMapper.updateById(entity);
        appendLog(entity, "ASSIGN", fromStatus, entity.getStatus(), request.remark());
        return toDetail(entity);
    }

    @Transactional
    public WorkOrderDetail accept(Long id) {
        AuthUser currentUser = SecurityUtils.currentUser();
        WorkOrderEntity entity = getRequired(id, currentUser);
        assertStatus(entity, "PENDING_ASSIGN", "PENDING_PROCESS");
        assertCanProcess(entity, currentUser);
        String fromStatus = entity.getStatus();
        entity.setStatus("PROCESSING");
        entity.setAcceptedAt(LocalDateTime.now());
        if (entity.getAssigneeUserId() == null) {
            entity.setAssigneeUserId(currentUser.userId());
        }
        workOrderMapper.updateById(entity);
        appendLog(entity, "ACCEPT", fromStatus, entity.getStatus(), "accepted");
        return toDetail(entity);
    }

    @Transactional
    public WorkOrderDetail complete(Long id, WorkOrderActionRequest request) {
        AuthUser currentUser = SecurityUtils.currentUser();
        WorkOrderEntity entity = getRequired(id, currentUser);
        assertStatus(entity, "PROCESSING");
        assertCanProcess(entity, currentUser);
        String fromStatus = entity.getStatus();
        entity.setStatus("PENDING_REVIEW");
        entity.setCompletedAt(LocalDateTime.now());
        entity.setDescription(request.processRemark());
        workOrderMapper.updateById(entity);
        appendLog(entity, "COMPLETE", fromStatus, entity.getStatus(), request.processRemark());
        return toDetail(entity);
    }

    @Transactional
    public WorkOrderDetail review(Long id, WorkOrderReviewRequest request) {
        WorkOrderEntity entity = getRequired(id, SecurityUtils.currentUser());
        assertStatus(entity, "PENDING_REVIEW");
        String fromStatus = entity.getStatus();
        entity.setStatus(request.approved() ? "DONE" : "PROCESSING");
        entity.setReviewedAt(LocalDateTime.now());
        workOrderMapper.updateById(entity);
        appendLog(entity, "REVIEW", fromStatus, entity.getStatus(), request.remark());
        return toDetail(entity);
    }

    @Transactional
    public WorkOrderCommentResponse createComment(Long workOrderId, WorkOrderCommentCreateRequest request) {
        AuthUser currentUser = SecurityUtils.currentUser();
        WorkOrderEntity workOrder = getRequired(workOrderId, currentUser);

        WorkOrderCommentEntity comment = new WorkOrderCommentEntity();
        comment.setTenantId(workOrder.getTenantId());
        comment.setWorkOrderId(workOrder.getId());
        comment.setCommenterUserId(currentUser.userId());
        comment.setContent(request.content());
        workOrderCommentMapper.insert(comment);

        return toCommentResponse(comment, Map.of(currentUser.userId(), getUserById(currentUser.userId())));
    }

    public Page<WorkOrderCommentResponse> listComments(Long workOrderId, int page, int size) {
        if (page < 1) {
            throw new BusinessException(4001, "page must be >= 1");
        }
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new BusinessException(4002, "size must be between " + MIN_SIZE + " and " + MAX_SIZE);
        }

        WorkOrderEntity workOrder = getRequired(workOrderId, SecurityUtils.currentUser());

        Page<WorkOrderCommentEntity> commentPage = new Page<>(page, size);
        LambdaQueryWrapper<WorkOrderCommentEntity> wrapper = new LambdaQueryWrapper<WorkOrderCommentEntity>()
                .eq(WorkOrderCommentEntity::getWorkOrderId, workOrder.getId())
                .eq(WorkOrderCommentEntity::getTenantId, workOrder.getTenantId())
                .orderByAsc(WorkOrderCommentEntity::getCreatedAt);

        workOrderCommentMapper.selectPage(commentPage, wrapper);

        Map<Long, UserAccountEntity> userMap = Map.of();
        if (!commentPage.getRecords().isEmpty()) {
            Set<Long> commenterIds = commentPage.getRecords().stream()
                    .map(WorkOrderCommentEntity::getCommenterUserId)
                    .filter(userId -> userId != null)
                    .collect(Collectors.toSet());
            if (!commenterIds.isEmpty()) {
                List<UserAccountEntity> users = userAccountMapper.selectBatchIds(commenterIds);
                userMap = users.stream()
                        .collect(Collectors.toMap(UserAccountEntity::getId, Function.identity()));
            }
        }

        List<WorkOrderCommentResponse> records = commentPage.getRecords().stream()
                .map(comment -> toCommentResponse(comment, userMap))
                .toList();

        Page<WorkOrderCommentResponse> result = new Page<>();
        result.setCurrent(commentPage.getCurrent());
        result.setSize(commentPage.getSize());
        result.setTotal(commentPage.getTotal());
        result.setRecords(records);
        return result;
    }

    private UserAccountEntity getUserById(Long userId) {
        return userAccountMapper.selectById(userId);
    }

    private WorkOrderCommentResponse toCommentResponse(WorkOrderCommentEntity entity, Map<Long, UserAccountEntity> userMap) {
        String nickname = resolveOperatorNickname(entity.getCommenterUserId(), userMap);
        return new WorkOrderCommentResponse(
                entity.getId(),
                entity.getWorkOrderId(),
                entity.getCommenterUserId(),
                nickname,
                entity.getContent(),
                entity.getCreatedAt()
        );
    }

    private WorkOrderEntity getRequired(Long id, AuthUser currentUser) {
        WorkOrderEntity entity = workOrderMapper.selectOne(scopedQuery(currentUser)
                .eq(WorkOrderEntity::getId, id)
                .last("limit 1"));
        if (entity == null) {
            throw new BusinessException("work order not found");
        }
        return entity;
    }

    private LambdaQueryWrapper<WorkOrderEntity> scopedQuery(AuthUser currentUser) {
        LambdaQueryWrapper<WorkOrderEntity> wrapper = new LambdaQueryWrapper<WorkOrderEntity>()
                .eq(WorkOrderEntity::getTenantId, currentUser.tenantId())
                .eq(WorkOrderEntity::getDeleted, 0);

        if (SecurityUtils.hasAnyRole("TENANT_ADMIN", "AUDITOR")) {
            return wrapper;
        }
        if (SecurityUtils.hasAnyRole("MAINTAINER")) {
            return wrapper.eq(WorkOrderEntity::getAssigneeUserId, currentUser.userId());
        }
        return wrapper.eq(WorkOrderEntity::getReporterUserId, currentUser.userId());
    }

    private void assertCanProcess(WorkOrderEntity entity, AuthUser currentUser) {
        if (SecurityUtils.hasAnyRole("TENANT_ADMIN")) {
            return;
        }
        if (!SecurityUtils.hasAnyRole("MAINTAINER")) {
            throw new BusinessException(4030, "no permission to process this work order");
        }
        if (entity.getAssigneeUserId() != null && !entity.getAssigneeUserId().equals(currentUser.userId())) {
            throw new BusinessException(4031, "work order is assigned to another maintainer");
        }
    }

    private void assertStatus(WorkOrderEntity entity, String... allowedStatuses) {
        for (String status : allowedStatuses) {
            if (status.equals(entity.getStatus())) {
                return;
            }
        }
        throw new BusinessException("invalid work order status: " + entity.getStatus());
    }

    private void appendLog(WorkOrderEntity entity, String actionType, String fromStatus, String toStatus, String remark) {
        AuthUser currentUser = SecurityUtils.currentUser();
        WorkOrderLogEntity log = new WorkOrderLogEntity();
        log.setTenantId(entity.getTenantId());
        log.setWorkOrderId(entity.getId());
        log.setActionType(actionType);
        log.setOperatorUserId(currentUser.userId());
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setRemark(remark);
        workOrderLogMapper.insert(log);
    }

    private WorkOrderDetail toDetail(WorkOrderEntity entity) {
        return new WorkOrderDetail(
                entity.getId(),
                entity.getOrderNo(),
                entity.getAssetId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getPriority(),
                entity.getStatus(),
                entity.getAssigneeUserId()
        );
    }

    private WorkOrderSummary toSummary(WorkOrderEntity entity) {
        return new WorkOrderSummary(
                entity.getId(),
                entity.getOrderNo(),
                entity.getAssetId(),
                entity.getTitle(),
                entity.getPriority(),
                entity.getStatus(),
                entity.getReporterUserId(),
                entity.getAssigneeUserId(),
                entity.getCreatedAt()
        );
    }

    private WorkOrderLogResponse toLogResponse(WorkOrderLogEntity entity, Map<Long, UserAccountEntity> userMap) {
        String nickname = resolveOperatorNickname(entity.getOperatorUserId(), userMap);
        return new WorkOrderLogResponse(
                entity.getId(),
                entity.getActionType(),
                entity.getOperatorUserId(),
                nickname,
                entity.getFromStatus(),
                entity.getToStatus(),
                entity.getRemark(),
                entity.getCreatedAt()
        );
    }

    private String resolveOperatorNickname(Long operatorUserId, Map<Long, UserAccountEntity> userMap) {
        if (operatorUserId == null) {
            return null;
        }
        UserAccountEntity user = userMap.get(operatorUserId);
        if (user == null) {
            return null;
        }
        String nickname = user.getNickname();
        if (nickname == null || nickname.isBlank()) {
            return null;
        }
        return nickname;
    }

    private String generateOrderNo() {
        return "WO"
                + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())
                + ThreadLocalRandom.current().nextInt(100, 1000);
    }
}
