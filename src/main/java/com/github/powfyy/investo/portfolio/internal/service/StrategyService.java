package com.github.powfyy.investo.portfolio.internal.service;

import com.github.powfyy.investo.portfolio.api.rest.dto.*;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentQuoteEntity;
import com.github.powfyy.investo.rebalancing.api.SearchLimitExceededException;
import com.github.powfyy.investo.rebalancing.api.dto.*;
import com.github.powfyy.investo.rebalancing.api.service.RebalancingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

import static java.math.BigDecimal.ZERO;

/** Загружает цели, остатки и локальные рыночные данные в одном снимке PostgreSQL. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class StrategyService {

    private final PortfolioService portfolios;
    private final CategoryService categories;
    private final PortfolioViewService views;
    private final RebalancingService rebalancing;

    /** Позиции без остатка имеют нулевую стоимость и для анализа не требуют котировки. */
    public CategoryAnalysisDto analyze(UUID owner, UUID portfolioId, UUID categoryId) {
        var tree = categories.positions(owner, portfolioId, categoryId);
        var rates = new HashMap<String, BigDecimal>();
        var cash = ZERO;
        for (var row : views.cash(owner, portfolioId, null)) {
            cash = cash.add(row.balance().multiply(rate(rates, row.currency())));
        }
        var quantities = new HashMap<Long, BigDecimal>();
        for (var row : views.positions(owner, portfolioId, null)) {
            quantities.merge(row.instrumentId(), row.quantity(), BigDecimal::add);
        }
        var quotes = views.prices(quantities.keySet());
        var values = new HashMap<Long, BigDecimal>();
        quantities.forEach((id, quantity) -> {
            var quote = quotes.get(id);
            var price = price(id, quote);
            values.put(id, quantity.multiply(price).multiply(rate(rates, quote.getListing().getTradingCurrency())));
        });
        return CategoryAnalysis.calculate(categoryId, tree, cash, values);
    }

    /**
     * Расчёт использует весь портфель. Ограничение счёта и архивация запрещают сделки,
     * сохраняя вклад уже имеющихся активов в стоимость портфеля.
     */
    public RecommendationDto recommend(UUID owner, UUID portfolioId, RecommendationRequestDto request) {
        var trees = categories.strategies(owner, portfolioId);
        var selected = trees.get(request.selectedCategoryId());
        if (selected == null) {
            throw PortfolioService.missing();
        }
        if (selected.isEmpty()) {
            throw unavailable("В выбранной категории нет позиций");
        }
        var empty = trees.keySet().stream().filter(id -> trees.get(id).isEmpty()).toList();
        empty.forEach(trees::remove);
        var accounts = portfolios.accounts(owner, portfolioId);
        if (request.accountId() != null) {
            var account = accounts.stream().filter(a -> a.id().equals(request.accountId()))
                .findFirst().orElseThrow(PortfolioService::missing);
            if (account.archived()) {
                throw unavailable("Нельзя рекомендовать сделки на архивном счёте");
            }
        }
        var balances = new HashMap<BudgetDto, BigDecimal>();
        for (var cash : views.cash(owner, portfolioId, null)) {
            balances.put(new BudgetDto(cash.accountId(), cash.currency()), cash.balance());
        }
        if (request.additionalFunds().signum() > 0) {
            var currency = PortfolioService.currency(request.currency());
            balances.merge(new BudgetDto(request.accountId(), currency), request.additionalFunds(), BigDecimal::add);
        }

        var ids = new TreeSet<Long>();
        selected.forEach(p -> p.instruments().forEach(i -> ids.add(i.instrumentId())));
        var quantities = new HashMap<UUID, Map<Long, BigDecimal>>();
        for (var row : views.positions(owner, portfolioId, null)) {
            if (!ids.contains(row.instrumentId())) {
                throw unavailable("В выбранной категории отсутствует инструмент " + row.instrumentId());
            }
            quantities.computeIfAbsent(row.accountId(), key -> new HashMap<>()).put(row.instrumentId(), row.quantity());
        }
        var rates = new HashMap<String, BigDecimal>();
        balances.keySet().forEach(budget -> rate(rates, budget.currency()));
        var quotes = views.prices(ids);
        var assets = new ArrayList<AssetDto>();
        for (var id : ids) {
            var quote = quotes.get(id);
            var price = price(id, quote);
            var listing = quote.getListing();
            var currency = listing.getTradingCurrency();
            rate(rates, currency);
            if (listing.getLotSize().signum() <= 0) {
                throw unavailable("Некорректный размер лота инструмента " + id);
            }
            for (var account : accounts) {
                var quantity = quantities.getOrDefault(account.id(), Map.of()).getOrDefault(id, ZERO);
                boolean tradable = !account.archived() && listing.getInstrument().isActive()
                    && (request.accountId() == null || account.id().equals(request.accountId()));
                if (!tradable && quantity.signum() == 0) {
                    continue;
                }
                var budget = new BudgetDto(account.id(), currency);
                balances.putIfAbsent(budget, ZERO);
                assets.add(new AssetDto(budget, id, listing.getId(), quantity, listing.getLotSize(), price, tradable));
            }
        }
        var problem = new RebalancingProblemDto(request.selectedCategoryId(), trees, balances, rates,
            assets, request.allowSelling(), request.mode());
        try {
            var result = rebalancing.calculate(problem);
            var trades = result.trades().stream().map(t -> trade(t, quotes.get(t.instrumentId()))).toList();
            var cash = result.remainingCash().entrySet().stream()
                .map(e -> new CashDto(e.getKey().accountId(), e.getKey().currency(), e.getValue()))
                .sorted(Comparator.comparing(CashDto::accountId).thenComparing(CashDto::currency)).toList();
            return new RecommendationDto(result.selectedCategoryId(), request.mode(), trades, cash,
                result.categoryImpacts(), empty);
        } catch (SearchLimitExceededException | IllegalArgumentException ex) {
            throw unavailable(ex.getMessage());
        }
    }

    private RecommendedTradeDto trade(TradeDto trade, InstrumentQuoteEntity quote) {
        var lotSize = quote.getListing().getLotSize();
        var price = price(trade.instrumentId(), quote);
        var amount = price.multiply(lotSize).multiply(new BigDecimal(trade.lots()));
        return new RecommendedTradeDto(trade.budget().accountId(), trade.instrumentId(), trade.listingId(),
            trade.direction(), trade.lots(), lotSize, price, amount, trade.budget().currency());
    }

    private BigDecimal rate(Map<String, BigDecimal> rates, String currency) {
        var rate = rates.computeIfAbsent(currency, views::rubRate);
        if (rate == null) {
            throw unavailable("Отсутствует курс к рублю для " + currency);
        }
        return rate;
    }

    private BigDecimal price(long instrumentId, InstrumentQuoteEntity quote) {
        var price = PortfolioViewService.unitPrice(quote);
        if (price == null || price.signum() <= 0) {
            throw unavailable("Нет данных для оценки инструмента " + instrumentId);
        }
        return price;
    }

    private ResponseStatusException unavailable(String message) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, message);
    }
}
