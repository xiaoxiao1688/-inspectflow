package com.xiaoxiao1688.inspectflow.asset.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaoxiao1688.inspectflow.asset.dto.AssetCreateRequest;
import com.xiaoxiao1688.inspectflow.asset.dto.AssetResponse;
import com.xiaoxiao1688.inspectflow.asset.entity.AssetEntity;
import com.xiaoxiao1688.inspectflow.asset.mapper.AssetMapper;
import com.xiaoxiao1688.inspectflow.common.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AssetService {

    private static final long DEMO_TENANT_ID = 1L;

    private final AssetMapper assetMapper;

    public AssetService(AssetMapper assetMapper) {
        this.assetMapper = assetMapper;
    }

    @Transactional
    public AssetResponse create(AssetCreateRequest request) {
        boolean exists = assetMapper.selectCount(new LambdaQueryWrapper<AssetEntity>()
                .eq(AssetEntity::getTenantId, DEMO_TENANT_ID)
                .eq(AssetEntity::getCode, request.code())
                .eq(AssetEntity::getDeleted, 0)) > 0;
        if (exists) {
            throw new BusinessException("asset code already exists");
        }

        AssetEntity entity = new AssetEntity();
        entity.setTenantId(DEMO_TENANT_ID);
        entity.setName(request.name());
        entity.setCode(request.code());
        entity.setCategory(request.category());
        entity.setLocation(request.location());
        entity.setOwnerUserId(request.ownerUserId());
        entity.setStatus("ENABLED");
        entity.setNeedsCalibration(request.needsCalibration() != null ? request.needsCalibration() : 0);
        entity.setCalibrationDueDate(request.calibrationDueDate());
        entity.setCertificateNumber(request.certificateNumber());
        entity.setDeleted(0);
        assetMapper.insert(entity);
        return toResponse(entity);
    }

    public List<AssetResponse> list(String keyword) {
        return assetMapper.selectList(new LambdaQueryWrapper<AssetEntity>()
                        .eq(AssetEntity::getDeleted, 0)
                        .and(keyword != null && !keyword.isBlank(), wrapper -> wrapper
                                .like(AssetEntity::getName, keyword)
                                .or()
                                .like(AssetEntity::getCode, keyword)
                                .or()
                                .like(AssetEntity::getLocation, keyword))
                        .orderByDesc(AssetEntity::getCreatedAt)
                        .last("limit 100"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private AssetResponse toResponse(AssetEntity entity) {
        return new AssetResponse(
                entity.getId(),
                entity.getName(),
                entity.getCode(),
                entity.getCategory(),
                entity.getLocation(),
                entity.getOwnerUserId(),
                entity.getStatus(),
                entity.getNeedsCalibration(),
                entity.getCalibrationDueDate(),
                entity.getCertificateNumber()
        );
    }
}
