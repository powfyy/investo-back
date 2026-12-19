package com.github.powfyy.investo.portfolio.internal.repository.portfolio;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PortfolioTransactionRepository extends JpaRepository<PortfolioTransactionEntity, UUID> {
}
