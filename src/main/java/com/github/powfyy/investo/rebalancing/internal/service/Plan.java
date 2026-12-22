package com.github.powfyy.investo.rebalancing.internal.service;

import com.github.powfyy.investo.rebalancing.api.dto.BudgetDto;
import com.github.powfyy.investo.rebalancing.api.dto.TradeDto;
import com.github.powfyy.investo.rebalancing.internal.dto.OptionDto;

import java.math.BigDecimal;
import java.util.*;

import static java.math.BigDecimal.ZERO;

/**
 * Изменяемое состояние одной рекомендации. Оба алгоритма меняют его через {@link #set}
 * и сохраняют независимую {@link #copy() копию} лучшего плана.
 * <ul>
 * <li>{@code cash} — свободные деньги после сделок в валюте соответствующего бюджета.</li>
 * <li>{@code gaps} — сколько рублей нужно добавить в каждую целевую группу до цели.
 * Отрицательное значение означает превышение цели.</li>
 * <li>{@code lots} — итоговая сделка относительно исходной позиции. Плюс означает покупку,
 * минус — продажу. Отсутствие записи означает, что позиция не меняется.</li>
 * </ul>
 */
public final class Plan {

    final Map<BudgetDto, BigDecimal> cash;
    final List<BigDecimal> gaps;
    final Map<OptionDto, BigDecimal> lots = new LinkedHashMap<>();

    Plan(Map<BudgetDto, BigDecimal> cash, List<BigDecimal> gaps) {
        this.cash = new HashMap<>(cash);
        this.gaps = new ArrayList<>(gaps);
    }

    Plan copy() {
        var copy = new Plan(cash, gaps);
        copy.lots.putAll(lots);
        return copy;
    }

    /**
     * Заменяет сделку по позиции и обновляет бюджет и дефицит на разницу между новой
     * и прежней сделками. Например, замена покупки трёх лотов покупкой одного возвращает
     * стоимость двух лотов в бюджет и увеличивает дефицит группы на их стоимость в рублях.
     * <p>
     * Вызывающий алгоритм проверяет доступность денег и допустимый объём продажи.
     *
     * @param option позиция и параметры одного лота
     * @param quantity итоговое число лотов со знаком. Ноль отменяет сделку
     */
    void set(OptionDto option, BigDecimal quantity) {
        var delta = quantity.subtract(lots.getOrDefault(option, ZERO));
        cash.merge(option.asset().budget(), option.cost().multiply(delta).negate(), BigDecimal::add);
        gaps.set(option.group(), gaps.get(option.group()).subtract(option.rub().multiply(delta)));
        if (quantity.signum() == 0) {
            lots.remove(option);
        } else {
            lots.put(option, quantity);
        }
    }

    /**
     * Сумма модулей дефицитов в рублях. Избыток одной группы не компенсирует нехватку другой.
     */
    BigDecimal error() {
        return error(gaps);
    }

    static BigDecimal error(List<BigDecimal> gaps) {
        return gaps.stream().map(BigDecimal::abs).reduce(ZERO, BigDecimal::add);
    }

    /**
     * Суммарная стоимость покупок и продаж в рублях. Обе стороны учитываются с плюсом.
     */
    private BigDecimal turnover() {
        return lots.entrySet().stream().map(e -> e.getKey().rub().multiply(e.getValue().abs()))
            .reduce(ZERO, BigDecimal::add);
    }

    /**
     * Сравнивает сначала отклонение, затем оборот, затем число сделок.
     * При полном равенстве сохраняется ранее найденный план.
     */
    boolean betterThan(Plan other) {
        int comparison = error().compareTo(other.error());
        if (comparison == 0) {
            comparison = turnover().compareTo(other.turnover());
        }
        return comparison < 0 || comparison == 0 && lots.size() < other.lots.size();
    }

    /**
     * Выносит знак сделки в направление и ставит продажи перед покупками,
     * поскольку выручка может входить в бюджет покупок.
     */
    List<TradeDto> trades() {
        var result = new ArrayList<TradeDto>();
        lots.forEach((option, count) -> {
            var asset = option.asset();
            result.add(new TradeDto(asset.budget(), asset.instrumentId(), asset.listingId(),
                count.signum() < 0 ? TradeDto.Direction.SELL : TradeDto.Direction.BUY, count.abs().toBigIntegerExact()));
        });
        result.sort(Comparator.comparing(trade -> trade.direction() == TradeDto.Direction.BUY));
        return List.copyOf(result);
    }
}
