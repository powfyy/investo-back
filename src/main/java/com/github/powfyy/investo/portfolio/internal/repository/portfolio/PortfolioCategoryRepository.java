package com.github.powfyy.investo.portfolio.internal.repository.portfolio;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PortfolioCategoryRepository extends JpaRepository<PortfolioCategoryEntity, UUID> {

    List<PortfolioCategoryEntity> findAllByPortfolioIdOrderByNameAscIdAsc(UUID portfolioId);

    Optional<PortfolioCategoryEntity> findByIdAndPortfolioId(UUID id, UUID portfolioId);
}
