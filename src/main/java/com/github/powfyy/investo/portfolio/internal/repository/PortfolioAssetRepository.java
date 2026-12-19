package com.github.powfyy.investo.portfolio.internal.repository;

import com.github.powfyy.investo.portfolio.internal.entity.PortfolioAssetEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PortfolioAssetRepository extends JpaRepository<PortfolioAssetEntity, UUID> {
}
