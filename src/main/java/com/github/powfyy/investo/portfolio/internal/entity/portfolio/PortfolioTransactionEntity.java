package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import com.github.powfyy.investo.common.api.AuditedEntity;
import com.github.powfyy.investo.portfolio.internal.entity.enumeration.TransactionType;
import com.github.powfyy.investo.portfolio.internal.entity.enumeration.converter.TransactionTypeConverter;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

/**
 * Таблица {@code portfolio_transactions}. История операций, по которой восстанавливаются позиции и денежные остатки счёта.
 */
@Getter
@Setter
@Entity
@Table(name = "portfolio_transactions")
public class PortfolioTransactionEntity extends AuditedEntity {

    /**
     * Идентификатор операции ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Порядок добавления в журнал ({@code entry_order}). База данных присваивает номер при вставке.
     * При одинаковом времени операций он определяет порядок пересчёта остатков.
     */
    @Column(name = "entry_order", insertable = false, updatable = false)
    private long entryOrder;

    /**
     * Счёт, на котором проведена операция ({@code account_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private PortfolioAccountEntity account;

    /**
     * Бумага, если операция связана с конкретным инструментом ({@code instrument_id}).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instrument_id")
    private InstrumentEntity instrument;

    /**
     * Вид операции, определяющий направление движения средств или бумаг ({@code type}).
     */
    @Convert(converter = TransactionTypeConverter.class)
    @Column(name = "type", nullable = false)
    private TransactionType type;

    /**
     * Количество бумаг в штуках ({@code quantity}).
     */
    @Column(name = "quantity", precision = 24, scale = 8)
    private BigDecimal quantity;

    /**
     * Цена одной бумаги в валюте операции ({@code price}).
     */
    @Column(name = "price", precision = 24, scale = 10)
    private BigDecimal price;

    /**
     * Сумма операции до комиссий и налогов без знака направления ({@code amount}).
     */
    @Column(name = "amount", nullable = false, precision = 24, scale = 8)
    private BigDecimal amount;

    /**
     * Валюта суммы операции ({@code currency}).
     */
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /**
     * Комиссия по операции в валюте операции ({@code commission}).
     */
    @Column(name = "commission", nullable = false, precision = 24, scale = 8)
    private BigDecimal commission = BigDecimal.ZERO;

    /**
     * Ставка в процентах на момент расчёта комиссии ({@code applied_commission_rate}).
     * При {@code null} сумма комиссии фиксирована и не зависит от суммы сделки.
     */
    @Column(name = "applied_commission_rate", precision = 11, scale = 8)
    private BigDecimal appliedCommissionRate;

    /**
     * Налог по операции в валюте операции ({@code tax}).
     */
    @Column(name = "tax", nullable = false, precision = 24, scale = 8)
    private BigDecimal tax = BigDecimal.ZERO;

    /**
     * Накопленный купонный доход по сделке с облигациями ({@code accrued_interest}).
     */
    @Column(name = "accrued_interest", precision = 24, scale = 8)
    private BigDecimal accruedInterest;

    /**
     * Количество единиц основной валюты портфеля за единицу валюты операции ({@code exchange_rate}).
     */
    @Column(name = "exchange_rate", precision = 24, scale = 10)
    private BigDecimal exchangeRate;

    /**
     * Момент совершения операции ({@code transaction_date}).
     */
    @Column(name = "transaction_date", nullable = false)
    private Instant transactionDate;

    /**
     * Дата фактических расчётов по сделке ({@code settlement_date}).
     */
    @Column(name = "settlement_date")
    private LocalDate settlementDate;

    /**
     * Комментарий к операции ({@code description}).
     */
    @Column(name = "description", columnDefinition = "text")
    private String description;

    /**
     * Источник операции, по умолчанию ручной ввод ({@code source}).
     */
    @Column(name = "source", nullable = false, length = 30)
    private String source = "MANUAL";

    /**
     * Идентификатор операции во внешней системе ({@code external_id}).
     */
    @Column(name = "external_id", length = 255)
    private String externalId;
}
