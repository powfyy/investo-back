package com.github.powfyy.investo.rebalancing.internal.service;

import com.github.powfyy.investo.rebalancing.api.dto.AssetDto;
import com.github.powfyy.investo.rebalancing.api.dto.BudgetDto;
import com.github.powfyy.investo.rebalancing.api.dto.CategoryImpactDto;
import com.github.powfyy.investo.rebalancing.api.dto.PositionTargetDto;
import com.github.powfyy.investo.rebalancing.api.dto.RebalancingProblemDto;
import com.github.powfyy.investo.rebalancing.api.dto.RebalancingResultDto;
import com.github.powfyy.investo.rebalancing.api.service.RebalancingService;
import com.github.powfyy.investo.rebalancing.internal.dto.OptionDto;
import jakarta.validation.ConstraintViolation;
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
        // Проверка ограничений, заданных аннотациями в DTO
        Set<ConstraintViolation<RebalancingProblemDto>> violations = validator.validate(problem);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        // Только цели выбранной категории влияют на подбор сделок
        List<PositionTargetDto> selected = problem.categories().get(problem.selectedCategoryId());
        if (selected == null) {
            throw new IllegalArgumentException("Выбранная категория отсутствует в портфеле");
        }

        // Пересчет вложенных целей в доли всего портфеля
        AllocationTargets targets = new AllocationTargets(selected);
        if (problem.rubRates().getOrDefault("RUB", ONE).compareTo(ONE) != 0) {
            throw new IllegalArgumentException("Курс RUB должен равняться единице");
        }

        // Сначала учитываем деньги на всех счетах в рублях, включая планируемое пополнение
        BigDecimal total = ZERO;
        for (Map.Entry<BudgetDto, BigDecimal> entry : problem.balances().entrySet()) {
            total = total.add(entry.getValue().multiply(rate(problem, entry.getKey())));
        }

        // Стоимость инструмента суммируем по всем счетам, а сделки подбираем отдельно для каждого счёта
        HashMap<Long, BigDecimal> values = new HashMap<>();
        HashMap<UUID, Set<Long>> positions = new HashMap<>();
        ArrayList<OptionDto> options = new ArrayList<>();
        for (AssetDto asset : problem.assets()) {
            BudgetDto budget = asset.budget();

            // Один инструмент может встречаться на разных счетах, но только один раз на каждом
            if (!positions.computeIfAbsent(budget.accountId(), id -> new HashSet<>()).add(asset.instrumentId())) {
                throw new IllegalArgumentException("Повтор инструмента на одном счёте");
            }

            // Инструменты без индивидуальных целей делят остаток целевой доли своей позиции
            int group = targets.group(asset.instrumentId());
            BigDecimal unitRub = asset.price().multiply(rate(problem, budget));
            BigDecimal value = asset.quantity().multiply(unitRub);
            values.merge(asset.instrumentId(), value, BigDecimal::add);
            total = total.add(value);

            // Даже если сделки запрещены, стоимость актива уже учтена в портфеле
            if (asset.tradable()) {
                if (!problem.balances().containsKey(budget)) {
                    throw new IllegalArgumentException("Отсутствует бюджет для сделки");
                }

                // Неполный лот остаётся на счёте даже при разрешённой продаже
                BigDecimal sellable = problem.allowSelling() ? asset.quantity().divide(asset.lotSize(), 0, RoundingMode.DOWN) : ZERO;

                // Цена лота в валюте торгов нужна для проверки бюджета, в рублях — для расчёта отклонения
                options.add(new OptionDto(asset, asset.lotSize().multiply(asset.price()),
                    asset.lotSize().multiply(unitRub), sellable, group));
            }
        }
        if (total.signum() == 0) {
            throw new IllegalArgumentException("Невозможно определить доли пустого портфеля");
        }

        // Начальный план без сделок. Для каждой группы из целевой суммы в рублях вычитаем фактическую
        Plan plan = new Plan(problem.balances(), targets.gaps(total, values));

        // Поиск плана с меньшей суммой абсолютных отклонений по группам
        switch (problem.mode()) {
            case ANNEALING -> plan = AnnealingSearch.run(options, plan);
            case EXACT -> plan = new ExactSearch().run(options, plan);
        }

        // Оценка одного и того же плана по всем категориям
        Map<UUID, CategoryImpactDto> impacts = preview(problem, targets, plan, total, values);
        return new RebalancingResultDto(plan.trades(), Map.copyOf(plan.cash), problem.selectedCategoryId(), impacts);
    }

    /**
     * Применяет подписанные количества лотов к рублёвой стоимости инструментов один раз.
     * Индексы групп различаются между категориями, поэтому каждое дерево группирует
     * исходный и итоговый снимки заново по идентификаторам инструментов.
     */
    private Map<UUID, CategoryImpactDto> preview(RebalancingProblemDto problem, AllocationTargets selected,
                                                Plan plan, BigDecimal total, Map<Long, BigDecimal> before) {
        // Сохраняем исходную оценку для сравнения. Покупки прибавляют стоимость, продажи вычитают
        HashMap<Long, BigDecimal> after = new HashMap<>(before);
        plan.lots.forEach((option, lots) ->
            after.merge(option.asset().instrumentId(), option.rub().multiply(lots), BigDecimal::add));

        // Для каждой категории заново распределяем стоимость инструментов по её целевым группам
        HashMap<UUID, CategoryImpactDto> impacts = new HashMap<>();
        problem.categories().forEach((id, tree) -> {
            AllocationTargets targets = id.equals(problem.selectedCategoryId()) ? selected : new AllocationTargets(tree);

            // Если категория не охватывает все бумаги до и после сделок, указываем, каких инструментов не хватает
            List<Long> missing = targets.missingInstruments(before, after);
            if (!missing.isEmpty()) {
                impacts.put(id, new CategoryImpactDto(null, null, null, missing));
                return;
            }

            // Делим отклонения в рублях на стоимость портфеля. Положительное изменение означает ухудшение
            BigDecimal initial = Plan.error(targets.gaps(total, before)).divide(total, 12, RoundingMode.HALF_UP);
            BigDecimal result = Plan.error(targets.gaps(total, after)).divide(total, 12, RoundingMode.HALF_UP);
            impacts.put(id, new CategoryImpactDto(initial, result, result.subtract(initial), List.of()));
        });
        return Map.copyOf(impacts);
    }

    /**
     * Возвращает рублёвую стоимость единицы валюты бюджета. Пересчёт нужен для оценки
     * и не даёт права оплачивать сделку деньгами из другой валюты.
     */
    private BigDecimal rate(RebalancingProblemDto problem, BudgetDto budget) {
        // Для рублёвого бюджета курс всегда равен единице, даже если RUB отсутствует в таблице курсов
        if ("RUB".equals(budget.currency())) {
            return ONE;
        }
        BigDecimal rate = problem.rubRates().get(budget.currency());
        if (rate == null) {
            throw new IllegalArgumentException("Нет курса " + budget.currency());
        }
        return rate;
    }
}
