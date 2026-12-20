package com.github.powfyy.investo.portfolio.internal.repository.portfolio;

import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Доступ к портфелям с проверкой владельца в запросе.
 */
public interface PortfolioRepository extends JpaRepository<PortfolioEntity, UUID> {

    /**
     * Возвращает все портфели владельца в порядке названий.
     */
    List<PortfolioEntity> findAllByOwnerIdOrderByName(UUID ownerId);

    /**
     * Находит портфель по идентификатору только у указанного владельца.
     */
    Optional<PortfolioEntity> findByIdAndOwnerId(UUID id, UUID ownerId);

    /**
     * Блокирует найденный портфель для записи до завершения текущей транзакции.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PortfolioEntity> findLockedByIdAndOwnerId(UUID id, UUID ownerId);
}
