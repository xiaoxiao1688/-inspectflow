package com.xiaoxiao1688.inspectflow.inspection.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionPlanCreateRequest;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionPlanResponse;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionPlanEntity;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionPlanPointEntity;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionTaskEntity;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionPlanMapper;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionPlanPointMapper;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class InspectionPlanService {

    private static final long DEMO_TENANT_ID = 1L;

    private final InspectionPlanMapper inspectionPlanMapper;
    private final InspectionPlanPointMapper inspectionPlanPointMapper;
    private final InspectionTaskMapper inspectionTaskMapper;

    public InspectionPlanService(
            InspectionPlanMapper inspectionPlanMapper,
            InspectionPlanPointMapper inspectionPlanPointMapper,
            InspectionTaskMapper inspectionTaskMapper
    ) {
        this.inspectionPlanMapper = inspectionPlanMapper;
        this.inspectionPlanPointMapper = inspectionPlanPointMapper;
        this.inspectionTaskMapper = inspectionTaskMapper;
    }

    @Transactional
    public InspectionPlanResponse create(InspectionPlanCreateRequest request) {
        InspectionPlanEntity entity = new InspectionPlanEntity();
        entity.setTenantId(DEMO_TENANT_ID);
        entity.setProjectId(request.projectId());
        entity.setName(request.name());
        entity.setFrequencyType(request.frequencyType());
        entity.setCronExpr(request.cronExpr());
        entity.setExecuteStartTime(parseTime(request.executeStartTime()));
        entity.setExecuteEndTime(parseTime(request.executeEndTime()));
        entity.setAssigneeUserId(request.assigneeUserId());
        entity.setStatus("ENABLED");
        entity.setDeleted(0);
        inspectionPlanMapper.insert(entity);

        for (Long pointId : request.pointIds()) {
            InspectionPlanPointEntity relation = new InspectionPlanPointEntity();
            relation.setTenantId(DEMO_TENANT_ID);
            relation.setPlanId(entity.getId());
            relation.setPointId(pointId);
            inspectionPlanPointMapper.insert(relation);
        }

        return new InspectionPlanResponse(
                entity.getId(),
                entity.getProjectId(),
                entity.getName(),
                entity.getFrequencyType(),
                entity.getAssigneeUserId(),
                request.pointIds()
        );
    }

    @Transactional
    public List<Long> generateTasks(Long planId, LocalDate taskDate) {
        InspectionPlanEntity plan = inspectionPlanMapper.selectById(planId);
        if (plan == null || Integer.valueOf(1).equals(plan.getDeleted())) {
            throw new BusinessException("inspection plan not found");
        }

        List<InspectionPlanPointEntity> points = inspectionPlanPointMapper.selectList(
                new LambdaQueryWrapper<InspectionPlanPointEntity>()
                        .eq(InspectionPlanPointEntity::getPlanId, planId)
        );
        if (points.isEmpty()) {
            throw new BusinessException("inspection plan has no bound points");
        }

        List<Long> createdTaskIds = new ArrayList<>();
        for (InspectionPlanPointEntity point : points) {
            boolean exists = inspectionTaskMapper.selectCount(
                    new LambdaQueryWrapper<InspectionTaskEntity>()
                            .eq(InspectionTaskEntity::getPlanId, planId)
                            .eq(InspectionTaskEntity::getPointId, point.getPointId())
                            .eq(InspectionTaskEntity::getTaskDate, taskDate)
                            .eq(InspectionTaskEntity::getDeleted, 0)
            ) > 0;
            if (exists) {
                continue;
            }

            InspectionTaskEntity task = new InspectionTaskEntity();
            task.setTenantId(plan.getTenantId());
            task.setPlanId(plan.getId());
            task.setProjectId(plan.getProjectId());
            task.setPointId(point.getPointId());
            task.setAssigneeUserId(plan.getAssigneeUserId());
            task.setTaskDate(taskDate);
            task.setExecuteStartAt(buildDateTime(taskDate, plan.getExecuteStartTime()));
            task.setExecuteEndAt(buildDateTime(taskDate, plan.getExecuteEndTime()));
            task.setStatus("PENDING");
            task.setSourceType("AUTO");
            task.setDeleted(0);
            inspectionTaskMapper.insert(task);
            createdTaskIds.add(task.getId());
        }
        return createdTaskIds;
    }

    private LocalTime parseTime(String value) {
        return value == null || value.isBlank() ? null : LocalTime.parse(value);
    }

    private LocalDateTime buildDateTime(LocalDate date, LocalTime time) {
        if (time == null) {
            return null;
        }
        return LocalDateTime.of(date, time);
    }
}
