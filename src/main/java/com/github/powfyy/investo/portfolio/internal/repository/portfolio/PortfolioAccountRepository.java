package com.github.powfyy.investo.portfolio.internal.repository.portfolio;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioAccountEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Счета портфеля, доступ к которому уже проверен сервисом.
 */
public interface PortfolioAccountRepository extends JpaRepository<PortfolioAccountEntity, UUID> {

    /**
     * Возвращает счета в порядке создания, включая архивные.
     */
    List<PortfolioAccountEntity> findAllByPortfolioIdOrderByCreatedDate(UUID portfolioId);

    /**
     * Находит счёт только в пределах указанного портфеля.
     */
    Optional<PortfolioAccountEntity> findByIdAndPortfolioId(UUID id, UUID portfolioId);
}
