package com.github.powfyy.investo.portfolio.internal.repository.portfolio;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioCashBalanceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PortfolioCashBalanceRepository extends JpaRepository<PortfolioCashBalanceEntity, UUID> {
}
