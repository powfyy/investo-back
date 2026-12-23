package com.github.powfyy.investo.portfolio.internal.service;

import com.github.powfyy.investo.portfolio.api.rest.dto.*;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentListingEntity;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentQuoteEntity;
import com.github.powfyy.investo.rebalancing.api.SearchLimitExceededException;
import com.github.powfyy.investo.rebalancing.api.dto.*;
import com.github.powfyy.investo.rebalancing.api.service.RebalancingService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

import static java.math.BigDecimal.ZERO;

/**
 * Загружает цели, остатки и локальные рыночные данные в одном снимке PostgreSQL.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class StrategyService {

    private final PortfolioService portfolios;
    private final CategoryService categories;
    private final PortfolioViewService views;
    private final RebalancingService rebalancing;

    /**
     * Рассчитывает фактические доли позиций категории и отклонения от целей.
     * Суммирует остатки каждого инструмента по всем счетам. В стоимость портфеля
     * входят также деньги и инструменты, не распределённые по позициям категории.
     * Позиции без остатка имеют нулевую стоимость и для анализа не требуют котировки.
     *
     * @param owner идентификатор аутентифицированного владельца
     * @param portfolioId идентификатор портфеля
     * @param categoryId идентификатор анализируемой категории
     * @return стоимость портфеля и денег в рублях, анализ позиций и идентификаторы
     *         инструментов вне категории
     * @throws ResponseStatusException 404, если портфель или категория недоступны владельцу, либо
     *         422, если для оценки не хватает цены или курса валюты
     */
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
     * Подбирает сделки по целям выбранной категории и оценивает их влияние на остальные категории.
     * Выбранная категория должна охватывать все инструменты портфеля. Для каждого её инструмента
     * нужна котировка, даже если его пока нет на счетах.
     * <p>
     * Оценка охватывает весь портфель. Сделки разрешены на выбранном активном счёте
     * или на всех активных счетах, если счёт не указан. Пополнение и сделки учитываются
     * только в прогнозе. Остатки на счетах сохраняются без изменений.
     *
     * @param owner идентификатор аутентифицированного владельца
     * @param portfolioId идентификатор портфеля
     * @param request выбранная категория, режим поиска, ограничения сделок и параметры пополнения
     * @return план сделок, прогноз остатков, отклонения до и после сделок по категориям
     *         и идентификаторы пустых категорий, исключённых из расчёта
     * @throws ResponseStatusException 404, если портфель, категория или счёт недоступны владельцу,
     *         либо 422, если выбран архивный счёт, данные неполны или некорректны
     *         либо превышен лимит точного поиска
     */
    public RecommendationDto recommend(@NonNull UUID owner,
                                       @NonNull UUID portfolioId,
                                       @NonNull RecommendationRequestDto request) {

        // Получение выбранной категории
        Map<UUID, List<PositionTargetDto>> trees = categories.getStrategies(owner, portfolioId);
        List<PositionTargetDto> selected = trees.get(request.selectedCategoryId());
        if (selected == null) {
            throw PortfolioService.missing();
        }
        if (selected.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "В выбранной категории нет позиций");
        }

        // Очистка пустых категорий
        List<UUID> empty = trees.keySet().stream().filter(id -> trees.get(id).isEmpty()).toList();
        empty.forEach(trees::remove);

        // Проверка выбранного счёта для сделок. В оценку входят все счета портфеля
        List<AccountDto> accounts = portfolios.accounts(owner, portfolioId);
        if (request.accountId() != null) {
            AccountDto account = accounts.stream().filter(a -> a.id().equals(request.accountId()))
                .findFirst().orElseThrow(PortfolioService::missing);
            if (account.archived()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Нельзя рекомендовать сделки на архивном счёте");
            }
        }

        // Формирование отдельного бюджета для каждой пары «счёт и валюта»
        HashMap<BudgetDto, BigDecimal> balances = new HashMap<>();
        for (CashDto cash : views.cash(owner, portfolioId, null)) {
            balances.put(new BudgetDto(cash.accountId(), cash.currency()), cash.balance());
        }

        // Учёт планируемого пополнения (только на время расчета)
        if (request.additionalFunds().signum() > 0) {
            String currency = PortfolioService.currency(request.currency());
            balances.merge(
                new BudgetDto(request.accountId(), currency), request.additionalFunds(), BigDecimal::add
            );
        }

        // Сбор инструментов выбранной категории, включая те, которых ещё нет в портфеле
        TreeSet<Long> ids = new TreeSet<>();
        selected.forEach(p -> p.instruments()
            .forEach(i -> ids.add(i.instrumentId()))
        );

        // Сбор остатков по счетам. Все инструменты портфеля должны входить в выбранную категорию
        HashMap<UUID, Map<Long, BigDecimal>> quantities = new HashMap<>();
        for (PositionDto row : views.positions(owner, portfolioId, null)) {
            if (!ids.contains(row.instrumentId())) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "В выбранной категории отсутствует инструмент " + row.instrumentId());
            }
            quantities.computeIfAbsent(
                row.accountId(),
                key -> new HashMap<>()).put(row.instrumentId(), row.quantity()
            );
        }

        // Загрузка курсов валют денежных остатков и котировок инструментов
        HashMap<String, BigDecimal> rates = new HashMap<>();
        balances.keySet().forEach(budget -> rate(rates, budget.currency()));
        Map<Long, InstrumentQuoteEntity> quotes = views.prices(ids);

        // Подготовка данных по каждому инструменту с учётом валюты торгов и размера лота
        ArrayList<AssetDto> assets = new ArrayList<>();
        for (Long id : ids) {
            InstrumentQuoteEntity quote = quotes.get(id);
            BigDecimal price = price(id, quote);
            InstrumentListingEntity listing = quote.getListing();
            String currency = listing.getTradingCurrency();
            rate(rates, currency);
            if (listing.getLotSize().signum() <= 0) {
                throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "Некорректный размер лота инструмента " + id
                );
            }
            for (AccountDto account : accounts) {
                BigDecimal quantity = quantities.getOrDefault(account.id(), Map.of()).getOrDefault(id, ZERO);
                // Флаг, определяющий разрешение торговли этим инструментом в этом счете
                boolean tradable = !account.archived() && listing.getInstrument().isActive()
                                   && (request.accountId() == null || account.id().equals(request.accountId()));

                // Имеющиеся бумаги учитываем в оценке. При нулевом остатке важна только возможность покупки
                if (!tradable && quantity.signum() == 0) {
                    continue;
                }

                // Даже при нулевом остатке денег продажа может пополнить бюджет в валюте торгов
                BudgetDto budget = new BudgetDto(account.id(), currency);
                balances.putIfAbsent(budget, ZERO);
                assets.add(new AssetDto(budget, id, listing.getId(), quantity, listing.getLotSize(), price, tradable));
            }
        }

        // Подбор сделок по целям выбранной категории и оценка их влияния на остальные категории
        RebalancingProblemDto problem = new RebalancingProblemDto(
            request.selectedCategoryId(), trees, balances, rates, assets, request.allowSelling(), request.mode()
        );
        try {
            RebalancingResultDto result = rebalancing.calculate(problem);

            // Расчёт сумм сделок и подготовка прогнозируемых остатков по счетам и валютам
            List<RecommendedTradeDto> trades = result.trades().stream()
                .map(t -> trade(t, quotes.get(t.instrumentId())))
                .toList();

            List<CashDto> cash = result.remainingCash().entrySet().stream()
                .map(e -> new CashDto(
                    e.getKey().accountId(),
                    e.getKey().currency(),
                    e.getValue()
                ))
                .sorted(Comparator.comparing(CashDto::accountId).thenComparing(CashDto::currency))
                .toList();

            return new RecommendationDto(
                result.selectedCategoryId(), request.mode(), trades, cash, result.categoryImpacts(), empty
            );
        } catch (SearchLimitExceededException | IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
        }
    }

    /**
     * Дополняет рекомендацию ценой единицы инструмента, размером лота и суммой сделки.
     * Сумма равна произведению цены, размера лота и числа лотов.
     *
     * @param trade сделка из результата ребалансировки
     * @param quote котировка, использованная при подборе сделки
     * @return рекомендация с суммой в валюте торгов без комиссий и налогов
     * @throws ResponseStatusException 422, если цена недоступна или неположительна
     */
    private RecommendedTradeDto trade(TradeDto trade, InstrumentQuoteEntity quote) {
        var lotSize = quote.getListing().getLotSize();
        var price = price(trade.instrumentId(), quote);
        var amount = price.multiply(lotSize).multiply(new BigDecimal(trade.lots()));
        return new RecommendedTradeDto(trade.budget().accountId(), trade.instrumentId(), trade.listingId(),
            trade.direction(), trade.lots(), lotSize, price, amount, trade.budget().currency());
    }

    /**
     * Загружает курс валюты к рублю при первом обращении и сохраняет его для текущего расчёта.
     *
     * @param rates курсы по кодам валют, общие для всех счетов в рамках расчёта
     * @param currency код валюты
     * @return стоимость единицы валюты в рублях, для RUB всегда единица
     * @throws ResponseStatusException 422, если курс валюты недоступен
     */
    private BigDecimal rate(Map<String, BigDecimal> rates, String currency) {
        var rate = rates.computeIfAbsent(currency, views::rubRate);
        if (rate == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,"Отсутствует курс к рублю для " + currency);
        }
        return rate;
    }

    /**
     * Проверяет цену одной единицы инструмента в валюте торгов.
     * Для облигаций {@link PortfolioViewService#unitPrice} переводит котировку
     * из процентов от номинала в денежную сумму и добавляет накопленный купонный доход.
     *
     * @param instrumentId идентификатор инструмента для сообщения об ошибке
     * @param quote котировка инструмента или {@code null}, если она отсутствует
     * @return положительная цена одной единицы инструмента
     * @throws ResponseStatusException 422, если данных для оценки недостаточно или цена неположительна
     */
    private BigDecimal price(long instrumentId, InstrumentQuoteEntity quote) {
        var price = PortfolioViewService.unitPrice(quote);
        if (price == null || price.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, "Нет данных для оценки инструмента " + instrumentId);
        }
        return price;
    }

}
