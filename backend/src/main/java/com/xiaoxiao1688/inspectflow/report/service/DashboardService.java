package com.xiaoxiao1688.inspectflow.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoxiao1688.inspectflow.asset.entity.AssetEntity;
import com.xiaoxiao1688.inspectflow.asset.mapper.AssetMapper;
import com.xiaoxiao1688.inspectflow.report.dto.DashboardSummary;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.mapper.WorkOrderMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class DashboardService {

    private final AssetMapper assetMapper;
    private final WorkOrderMapper workOrderMapper;

    public DashboardService(AssetMapper assetMapper, WorkOrderMapper workOrderMapper) {
        this.assetMapper = assetMapper;
        this.workOrderMapper = workOrderMapper;
    }

    public DashboardSummary summary() {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime startOfNextDay = today.plusDays(1).atStartOfDay();

        int pendingWorkOrderCount = Math.toIntExact(workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getDeleted, 0)
                        .in(WorkOrderEntity::getStatus, "PENDING_ASSIGN", "PENDING_PROCESS", "PROCESSING", "PENDING_REVIEW")
        ));

        int newWorkOrderCount = Math.toIntExact(workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getDeleted, 0)
                        .ge(WorkOrderEntity::getCreatedAt, startOfDay)
                        .lt(WorkOrderEntity::getCreatedAt, startOfNextDay)
        ));

        int doneWorkOrderCount = Math.toIntExact(workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getDeleted, 0)
                        .eq(WorkOrderEntity::getStatus, "DONE")
                        .ge(WorkOrderEntity::getCreatedAt, startOfDay)
                        .lt(WorkOrderEntity::getCreatedAt, startOfNextDay)
        ));

        int overdueWorkOrderCount = Math.toIntExact(workOrderMapper.selectCount(
                new LambdaQueryWrapper<WorkOrderEntity>()
                        .eq(WorkOrderEntity::getDeleted, 0)
                        .in(WorkOrderEntity::getStatus, "PENDING_PROCESS", "PROCESSING", "PENDING_REVIEW")
                        .apply("created_at < DATE_SUB(NOW(), INTERVAL 1 DAY)")
        ));

        int totalAssetCount = Math.toIntExact(assetMapper.selectCount(
                new LambdaQueryWrapper<AssetEntity>()
                        .eq(AssetEntity::getDeleted, 0)
        ));

        return new DashboardSummary(
                pendingWorkOrderCount,
                newWorkOrderCount,
                doneWorkOrderCount,
                overdueWorkOrderCount,
                totalAssetCount
        );
    }
}
