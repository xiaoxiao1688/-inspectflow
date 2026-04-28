package com.xiaoxiao1688.inspectflow.asset.dto;

public record AssetResponse(
        Long id,
        String name,
        String code,
        String category,
        String location,
        Long ownerUserId,
        String status
) {
}

