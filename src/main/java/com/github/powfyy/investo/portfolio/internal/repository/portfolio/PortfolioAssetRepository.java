package com.github.powfyy.investo.portfolio.internal.repository.portfolio;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioAssetEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Текущие позиции, рассчитанные по журналу операций.
 */
public interface PortfolioAssetRepository extends JpaRepository<PortfolioAssetEntity, UUID> {

    /**
     * Загружает позиции одного счёта для пересчёта или просмотра.
     */
    @EntityGraph(attributePaths = "instrument")
    List<PortfolioAssetEntity> findAllByAccountId(UUID accountId);

    /**
     * Возвращает позиции всех счетов портфеля с сохранением разбивки по счетам.
     */
    @EntityGraph(attributePaths = "instrument")
    List<PortfolioAssetEntity> findAllByAccountPortfolioId(UUID portfolioId);

    /**
     * Проверяет наличие записей, препятствующих удалению счёта.
     */
    boolean existsByAccountId(UUID accountId);
}
