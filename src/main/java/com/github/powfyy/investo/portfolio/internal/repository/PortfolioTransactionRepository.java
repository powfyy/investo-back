package com.github.powfyy.investo.portfolio.internal.repository;

import com.github.powfyy.investo.portfolio.internal.entity.PortfolioTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PortfolioTransactionRepository extends JpaRepository<PortfolioTransactionEntity, UUID> {
}
