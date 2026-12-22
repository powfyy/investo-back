package com.github.powfyy.investo.rebalancing.internal.service;

import com.github.powfyy.investo.rebalancing.api.dto.BudgetDto;
import com.github.powfyy.investo.rebalancing.api.dto.CategoryImpactDto;
import com.github.powfyy.investo.rebalancing.api.dto.PositionTargetDto;
import com.github.powfyy.investo.rebalancing.api.dto.RebalancingProblemDto;
import com.github.powfyy.investo.rebalancing.api.dto.RebalancingResultDto;
import com.github.powfyy.investo.rebalancing.api.service.RebalancingService;
import com.github.powfyy.investo.rebalancing.internal.dto.OptionDto;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.ZERO;

/**
 * Готовит общую для {@link ExactSearch} и {@link AnnealingSearch} модель портфеля.
 * Оценка объединяет позиции всех счетов в рублях. Для каждой доступной сделки сохраняются
 * две цены лота. Цена в валюте торгов определяет доступное количество лотов, рублёвая цена
 * определяет изменение стоимости целевой группы.
 */
@Service
@RequiredArgsConstructor
class PortfolioRebalancingService implements RebalancingService {

    private final Validator validator;

    @Override
    public void validatePositions(List<PositionTargetDto> positions) {
        new AllocationTargets(positions);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Дерево выбранной категории задаёт общую цель для всех счетов одного инструмента.
     * В стоимость портфеля V входят деньги и все позиции, включая недоступные для торговли.
     * В поиск попадают только позиции с {@code tradable = true}. Продать можно лишь полные лоты.
     * <p>
     * Для группы из {@link AllocationTargets} с целью t и стоимостью C исходный дефицит равен {@code V × t − C}.
     * При фиксированных ценах без комиссий сделки сохраняют V. Поэтому поиск сравнивает
     * суммы абсолютных дефицитов в рублях. Деление на V и округление выполняются только для ответа.
     */
    @Override
    public RebalancingResultDto calculate(RebalancingProblemDto problem) {
        var violations = validator.validate(problem);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        var selected = problem.categories().get(problem.selectedCategoryId());
        if (selected == null) {
            throw new IllegalArgumentException("Выбранная категория отсутствует в портфеле");
        }
        var targets = new AllocationTargets(selected);
        if (problem.rubRates().getOrDefault("RUB", ONE).compareTo(ONE) != 0) {
            throw new IllegalArgumentException("Курс RUB должен равняться единице");
        }

        var total = ZERO;
        for (var entry : problem.balances().entrySet()) {
            total = total.add(entry.getValue().multiply(rate(problem, entry.getKey())));
        }
        var values = new HashMap<Long, BigDecimal>();
        var positions = new HashMap<UUID, Set<Long>>();
        var options = new ArrayList<OptionDto>();
        for (var asset : problem.assets()) {
            var budget = asset.budget();
            if (!positions.computeIfAbsent(budget.accountId(), id -> new HashSet<>()).add(asset.instrumentId())) {
                throw new IllegalArgumentException("Повтор инструмента на одном счёте");
            }
            int group = targets.group(asset.instrumentId());
            var unitRub = asset.price().multiply(rate(problem, budget));
            var value = asset.quantity().multiply(unitRub);
            values.merge(asset.instrumentId(), value, BigDecimal::add);
            total = total.add(value);
            if (asset.tradable()) {
                if (!problem.balances().containsKey(budget)) {
                    throw new IllegalArgumentException("Отсутствует бюджет для сделки");
                }
                var sellable = problem.allowSelling() ? asset.quantity().divide(asset.lotSize(), 0, RoundingMode.DOWN) : ZERO;
                options.add(new OptionDto(asset, asset.lotSize().multiply(asset.price()),
                    asset.lotSize().multiply(unitRub), sellable, group));
            }
        }
        if (total.signum() == 0) {
            throw new IllegalArgumentException("Невозможно определить доли пустого портфеля");
        }
        var plan = new Plan(problem.balances(), targets.gaps(total, values));
        switch (problem.mode()) {
            case ANNEALING -> plan = AnnealingSearch.run(options, plan);
            case EXACT -> plan = new ExactSearch().run(options, plan);
        }
        var impacts = preview(problem, targets, plan, total, values);
        return new RebalancingResultDto(plan.trades(), Map.copyOf(plan.cash), problem.selectedCategoryId(), impacts);
    }

    /**
     * Применяет подписанные количества лотов к рублёвой стоимости инструментов один раз.
     * Индексы групп различаются между категориями, поэтому каждое дерево группирует
     * исходный и итоговый снимки заново по идентификаторам инструментов.
     */
    private Map<UUID, CategoryImpactDto> preview(RebalancingProblemDto problem, AllocationTargets selected,
                                                Plan plan, BigDecimal total, Map<Long, BigDecimal> before) {
        var after = new HashMap<>(before);
        plan.lots.forEach((option, lots) ->
            after.merge(option.asset().instrumentId(), option.rub().multiply(lots), BigDecimal::add));
        var impacts = new HashMap<UUID, CategoryImpactDto>();
        problem.categories().forEach((id, tree) -> {
            var targets = id.equals(problem.selectedCategoryId()) ? selected : new AllocationTargets(tree);
            var missing = targets.missingInstruments(before, after);
            if (!missing.isEmpty()) {
                impacts.put(id, new CategoryImpactDto(null, null, null, missing));
                return;
            }
            var initial = Plan.error(targets.gaps(total, before)).divide(total, 12, RoundingMode.HALF_UP);
            var result = Plan.error(targets.gaps(total, after)).divide(total, 12, RoundingMode.HALF_UP);
            impacts.put(id, new CategoryImpactDto(initial, result, result.subtract(initial), List.of()));
        });
        return Map.copyOf(impacts);
    }

    /**
     * Возвращает рублёвую стоимость единицы валюты бюджета. Пересчёт нужен для оценки
     * и не даёт права оплачивать сделку деньгами из другой валюты.
     */
    private BigDecimal rate(RebalancingProblemDto problem, BudgetDto budget) {
        if ("RUB".equals(budget.currency())) {
            return ONE;
        }
        var rate = problem.rubRates().get(budget.currency());
        if (rate == null) {
            throw new IllegalArgumentException("Нет курса " + budget.currency());
        }
        return rate;
    }
}
