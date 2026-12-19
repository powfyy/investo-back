package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import com.github.powfyy.investo.common.api.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code portfolio_cash_balances}. Остатки денежных средств портфеля по валютам.
 */
@Getter
@Setter
@Entity
@Table(name = "portfolio_cash_balances",
    uniqueConstraints = @UniqueConstraint(columnNames = {"portfolio_id", "currency"}))
public class PortfolioCashBalanceEntity extends AuditedEntity {

    /**
     * Идентификатор остатка ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Портфель, которому принадлежат средства ({@code portfolio_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portfolio_id", nullable = false)
    private PortfolioEntity portfolio;

    /**
     * Код валюты остатка ({@code currency}).
     */
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /**
     * Текущая сумма денежных средств в указанной валюте ({@code balance}).
     */
    @Column(name = "balance", nullable = false, precision = 24, scale = 8)
    private BigDecimal balance = BigDecimal.ZERO;

    /**
     * Версия записи для оптимистической блокировки ({@code version}).
     */
    @Version
    private long version;
}
