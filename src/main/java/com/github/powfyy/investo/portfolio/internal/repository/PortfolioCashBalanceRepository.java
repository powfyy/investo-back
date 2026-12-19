package com.github.powfyy.investo.portfolio.internal.repository;

import com.github.powfyy.investo.portfolio.internal.entity.PortfolioCashBalanceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PortfolioCashBalanceRepository extends JpaRepository<PortfolioCashBalanceEntity, UUID> {
}
