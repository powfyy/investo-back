package com.github.powfyy.investo.portfolio.internal.service;

import com.github.powfyy.investo.portfolio.api.rest.dto.CashDto;
import com.github.powfyy.investo.portfolio.api.rest.dto.PositionDto;
import com.github.powfyy.investo.portfolio.api.rest.dto.SummaryDto;
import com.github.powfyy.investo.portfolio.internal.entity.enumeration.InstrumentType;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.CurrencyRateHistoryEntity;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentQuoteEntity;
import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioAssetEntity;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.CurrencyRateHistoryRepository;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentQuoteRepository;
import com.github.powfyy.investo.portfolio.internal.repository.portfolio.PortfolioAssetRepository;
import com.github.powfyy.investo.portfolio.internal.repository.portfolio.PortfolioCashBalanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Читает позиции, остатки и рыночные данные в согласованном снимке базы.
 * Если идентификатор счёта не задан, учитывает все счета портфеля, включая архивные.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class PortfolioViewService {

    private final PortfolioService portfolios;
    private final PortfolioAssetRepository assets;
    private final PortfolioCashBalanceRepository balances;
    private final InstrumentQuoteRepository quotes;
    private final CurrencyRateHistoryRepository rates;

    /**
     * Возвращает количество и себестоимость бумаг отдельно для каждой пары счёта и инструмента.
     */
    public List<PositionDto> positions(UUID owner, UUID id, UUID accountId) {
        portfolios.owned(owner, id);
        return holdings(id, accountId).stream().map(row -> {
            var instrument = row.getInstrument();
            return new PositionDto(row.getAccount().getId(), instrument.getId(), instrument.getTicker(),
                instrument.getIsin(), instrument.getName(), instrument.getType().name(), instrument.getCurrency(),
                row.getQuantity(), row.getAveragePurchasePrice(), row.getCostBasis());
        }).toList();
    }

    private List<PortfolioAssetEntity> holdings(UUID id, UUID accountId) {
        if (accountId == null) {
            return assets.findAllByAccountPortfolioId(id);
        }
        portfolios.account(id, accountId);
        return assets.findAllByAccountId(accountId);
    }

    /**
     * Сохраняет исходную валюту и принадлежность остатка счёту, даже при запросе всего портфеля.
     */
    public List<CashDto> cash(UUID owner, UUID id, UUID accountId) {
        portfolios.owned(owner, id);
        if (accountId != null) {
            portfolios.account(id, accountId);
        }
        var rows = accountId == null ? balances.findAllByAccountPortfolioId(id) : balances.findAllByAccountId(accountId);
        return rows.stream().map(row -> new CashDto(row.getAccount().getId(), row.getCurrency(), row.getBalance()))
            .toList();
    }

    /**
     * Оценивает деньги и бумаги в валюте портфеля. Предпочитает котировку основного режима торгов.
     * Для облигации переводит процентную цену в деньги по номиналу и прибавляет накопленный купонный доход.
     * Если данных недостаточно, возвращает {@code null} для затронутой части оценки и общей суммы.
     */
    public SummaryDto summary(UUID owner, UUID id, UUID accountId) {
        var currency = portfolios.owned(owner, id).getMainCurrency();
        var cashAmounts = new HashMap<String, BigDecimal>();
        for (var row : cash(owner, id, accountId)) {
            cashAmounts.merge(row.currency(), row.balance(), BigDecimal::add);
        }
        var positions = holdings(id, accountId);
        var ids = positions.stream().map(row -> row.getInstrument().getId()).collect(Collectors.toSet());
        var prices = prices(ids);
        var missingQuotes = new TreeSet<Long>();
        var assetAmounts = new HashMap<String, BigDecimal>();
        for (var row : positions) {
            var instrument = row.getInstrument();
            var quote = prices.get(instrument.getId());
            var price = unitPrice(quote);
            if (price == null) {
                missingQuotes.add(instrument.getId());
                continue;
            }
            assetAmounts.merge(quote.getListing().getTradingCurrency(), price.multiply(row.getQuantity()), BigDecimal::add);
        }
        var missingRates = new TreeSet<String>();
        var rub = new HashMap<String, BigDecimal>();
        rub.put("RUB", BigDecimal.ONE);
        var cashValue = convert(cashAmounts, currency, rub, missingRates);
        var assetsValue = convert(assetAmounts, currency, rub, missingRates);
        if (!missingQuotes.isEmpty()) {
            assetsValue = null;
        }
        var total = cashValue == null || assetsValue == null ? null : cashValue.add(assetsValue);
        return new SummaryDto(currency, cashValue, assetsValue, total, List.copyOf(missingRates), List.copyOf(missingQuotes));
    }

    /** Единое правило выбора листинга для сводки, анализа и плана сделок. */
    Map<Long, InstrumentQuoteEntity> prices(Set<Long> ids) {
        var prices = new HashMap<Long, InstrumentQuoteEntity>();
        if (!ids.isEmpty()) {
            for (var quote : quotes.latestFor(ids)) {
                prices.putIfAbsent(quote.getListing().getInstrument().getId(), quote);
            }
        }
        return prices;
    }

    /** Цена одной бумаги в валюте торгов, для облигаций с учётом номинала и НКД. */
    static BigDecimal unitPrice(InstrumentQuoteEntity quote) {
        if (quote == null) {
            return null;
        }
        if (quote.getListing().getInstrument().getType() != InstrumentType.BOND) {
            return quote.getLastPrice();
        }
        if (quote.getFaceValue() == null || quote.getAccruedInterest() == null) {
            return null;
        }
        return quote.getLastPrice().multiply(quote.getFaceValue()).movePointLeft(2).add(quote.getAccruedInterest());
    }

    BigDecimal rubRate(String code) {
        if ("RUB".equals(code)) {
            return BigDecimal.ONE;
        }
        return rates.latestRubRate(code, LocalDate.now(ZoneId.of("Europe/Moscow")))
            .map(CurrencyRateHistoryEntity::getRate).filter(rate -> rate.signum() > 0).orElse(null);
    }

    /**
     * Пересчитывает суммы через рубль по последним доступным курсам на текущую дату по Москве.
     * Для сумм в целевой валюте курс не требуется.
     *
     * @param amounts суммы по исходным валютам
     * @param target валюта оценки
     * @param rub общий для расчёта кеш рублёвых курсов
     * @param missing набор, в который добавляются коды валют без доступного курса
     * @return сумма с восемью знаками после запятой или {@code null}, если пересчёт невозможен
     */
    private BigDecimal convert(Map<String, BigDecimal> amounts, String target, Map<String, BigDecimal> rub,
                               Set<String> missing) {
        var sum = BigDecimal.ZERO;
        boolean complete = true;
        for (var entry : amounts.entrySet()) {
            var source = entry.getKey();
            if (source.equals(target)) {
                sum = sum.add(entry.getValue());
                continue;
            }
            for (var code : List.of(source, target)) {
                if (!rub.containsKey(code)) {
                    rub.put(code, rubRate(code));
                }
                if (rub.get(code) == null) {
                    missing.add(code);
                    complete = false;
                }
            }
            if (complete) {
                sum = sum.add(entry.getValue().multiply(rub.get(source)).divide(rub.get(target), 12, RoundingMode.HALF_UP));
            }
        }
        return complete ? sum.setScale(8, RoundingMode.HALF_UP) : null;
    }
}
