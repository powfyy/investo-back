package com.github.powfyy.investo.portfolio.internal.repository;

import com.github.powfyy.investo.portfolio.internal.entity.PortfolioSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PortfolioSnapshotRepository extends JpaRepository<PortfolioSnapshotEntity, UUID> {
}
