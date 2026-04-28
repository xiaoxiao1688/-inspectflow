package com.xiaoxiao1688.inspectflow.inspection.service;

import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionRecordItemRequest;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionRecordSubmitRequest;
import com.xiaoxiao1688.inspectflow.inspection.dto.InspectionRecordSubmitResponse;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionRecordEntity;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionRecordItemEntity;
import com.xiaoxiao1688.inspectflow.inspection.entity.InspectionTaskEntity;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionRecordItemMapper;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionRecordMapper;
import com.xiaoxiao1688.inspectflow.inspection.mapper.InspectionTaskMapper;
import com.xiaoxiao1688.inspectflow.workorder.entity.WorkOrderEntity;
import com.xiaoxiao1688.inspectflow.workorder.service.WorkOrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class InspectionRecordService {

    private static final long DEMO_TENANT_ID = 1L;
    private static final long DEMO_USER_ID = 1L;

    private final InspectionTaskMapper inspectionTaskMapper;
    private final InspectionRecordMapper inspectionRecordMapper;
    private final InspectionRecordItemMapper inspectionRecordItemMapper;
    private final WorkOrderService workOrderService;

    public InspectionRecordService(
            InspectionTaskMapper inspectionTaskMapper,
            InspectionRecordMapper inspectionRecordMapper,
            InspectionRecordItemMapper inspectionRecordItemMapper,
            WorkOrderService workOrderService
    ) {
        this.inspectionTaskMapper = inspectionTaskMapper;
        this.inspectionRecordMapper = inspectionRecordMapper;
        this.inspectionRecordItemMapper = inspectionRecordItemMapper;
        this.workOrderService = workOrderService;
    }

    @Transactional
    public InspectionRecordSubmitResponse submit(InspectionRecordSubmitRequest request) {
        InspectionTaskEntity task = inspectionTaskMapper.selectById(request.taskId());
        if (task == null || Integer.valueOf(1).equals(task.getDeleted())) {
            throw new BusinessException("inspection task not found");
        }
        if ("COMPLETED".equalsIgnoreCase(task.getStatus())) {
            throw new BusinessException("inspection task already completed");
        }

        InspectionRecordEntity record = new InspectionRecordEntity();
        record.setTenantId(task.getTenantId() != null ? task.getTenantId() : DEMO_TENANT_ID);
        record.setTaskId(task.getId());
        record.setPointId(task.getPointId());
        record.setInspectorUserId(task.getAssigneeUserId() != null ? task.getAssigneeUserId() : DEMO_USER_ID);
        record.setResult(request.result());
        record.setRemark(request.remark());
        record.setSubmittedAt(LocalDateTime.now());
        record.setDeleted(0);
        inspectionRecordMapper.insert(record);

        saveRecordItems(record.getId(), record.getTenantId(), request.items());

        task.setStatus("COMPLETED");
        task.setExecuteEndAt(LocalDateTime.now());
        inspectionTaskMapper.updateById(task);

        Long workOrderId = null;
        boolean workOrderCreated = "ABNORMAL".equalsIgnoreCase(request.result());
        if (workOrderCreated) {
            WorkOrderEntity workOrder = workOrderService.createFromInspection(record, task);
            workOrderId = workOrder.getId();
        }

        return new InspectionRecordSubmitResponse(
                record.getId(),
                task.getId(),
                record.getResult(),
                workOrderCreated,
                workOrderId
        );
    }

    private void saveRecordItems(Long recordId, Long tenantId, List<InspectionRecordItemRequest> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        for (InspectionRecordItemRequest item : items) {
            InspectionRecordItemEntity entity = new InspectionRecordItemEntity();
            entity.setTenantId(tenantId);
            entity.setRecordId(recordId);
            entity.setItemName(item.itemName());
            entity.setItemResult(item.itemResult());
            entity.setItemValue(item.itemValue());
            entity.setCreatedAt(LocalDateTime.now());
            inspectionRecordItemMapper.insert(entity);
        }
    }
}
