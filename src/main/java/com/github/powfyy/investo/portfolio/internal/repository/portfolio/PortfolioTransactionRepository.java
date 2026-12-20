package com.github.powfyy.investo.portfolio.internal.repository.portfolio;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioTransactionEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Журнал операций по счетам портфеля.
 */
public interface PortfolioTransactionRepository extends JpaRepository<PortfolioTransactionEntity, UUID> {

    /**
     * Находит операцию, только если связанный с ней счёт принадлежит указанному портфелю.
     */
    Optional<PortfolioTransactionEntity> findByIdAndAccountPortfolioId(UUID id, UUID portfolioId);

    /**
     * Возвращает операции счёта в порядке пересчёта остатков. При совпадении времени учитывает порядок ввода.
     */
    List<PortfolioTransactionEntity> findAllByAccountIdOrderByTransactionDateAscEntryOrderAsc(UUID accountId);

    /**
     * Объединяет операции счетов портфеля в хронологическом порядке с учётом очерёдности ввода.
     */
    List<PortfolioTransactionEntity> findAllByAccountPortfolioIdOrderByTransactionDateAscEntryOrderAsc(UUID portfolioId);

    /**
     * Проверяет наличие истории на счёте, в том числе после закрытия всех позиций.
     */
    boolean existsByAccountId(UUID accountId);
}
