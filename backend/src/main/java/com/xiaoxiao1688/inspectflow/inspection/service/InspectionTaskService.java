package com.xiaoxiao1688.inspectflow.inspection.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionTaskSummary;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionTaskEntity;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionTaskMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InspectionTaskService {

    private final InspectionTaskMapper inspectionTaskMapper;

    public InspectionTaskService(InspectionTaskMapper inspectionTaskMapper) {
        this.inspectionTaskMapper = inspectionTaskMapper;
    }

    public List<InspectionTaskSummary> listByStatus(String status) {
        LambdaQueryWrapper<InspectionTaskEntity> wrapper = new LambdaQueryWrapper<InspectionTaskEntity>()
                .eq(InspectionTaskEntity::getDeleted, 0)
                .eq(status != null && !status.isBlank(), InspectionTaskEntity::getStatus, status)
                .orderByDesc(InspectionTaskEntity::getTaskDate)
                .last("limit 50");

        return inspectionTaskMapper.selectList(wrapper).stream()
                .map(task -> new InspectionTaskSummary(
                        task.getId(),
                        "Plan-" + task.getPlanId(),
                        "Point-" + task.getPointId(),
                        task.getTaskDate() != null ? task.getTaskDate().toString() : null,
                        task.getStatus(),
                        task.getAssigneeUserId()
                ))
                .toList();
    }
}

