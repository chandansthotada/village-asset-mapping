package com.village.assetmapping;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<Asset, Long> {
    long countByCondition(AssetCondition condition);
}
