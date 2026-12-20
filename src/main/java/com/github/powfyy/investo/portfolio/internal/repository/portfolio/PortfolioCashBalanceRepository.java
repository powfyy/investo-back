package com.github.powfyy.investo.portfolio.internal.repository.portfolio;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioCashBalanceEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Текущие денежные остатки, рассчитанные по журналу операций.
 */
public interface PortfolioCashBalanceRepository extends JpaRepository<PortfolioCashBalanceEntity, UUID> {

    /**
     * Загружает денежные остатки одного счёта для пересчёта или просмотра.
     */
    List<PortfolioCashBalanceEntity> findAllByAccountId(UUID accountId);

    /**
     * Возвращает денежные остатки всех счетов портфеля с сохранением разбивки по счетам.
     */
    List<PortfolioCashBalanceEntity> findAllByAccountPortfolioId(UUID portfolioId);

    /**
     * Проверяет наличие записей, препятствующих удалению счёта.
     */
    boolean existsByAccountId(UUID accountId);
}
