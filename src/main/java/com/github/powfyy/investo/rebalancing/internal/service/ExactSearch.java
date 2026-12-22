package com.github.powfyy.investo.rebalancing.internal.service;

import com.github.powfyy.investo.rebalancing.api.SearchLimitExceededException;
import com.github.powfyy.investo.rebalancing.internal.dto.OptionDto;

import java.math.BigDecimal;
import java.util.List;

import static java.math.BigDecimal.ONE;

/**
 * Полный перебор для небольших задач. Лимиты ограничивают глубину стека и число узлов.
 */
public final class ExactSearch {

    private static final int MAX_OPTIONS = 100;
    private static final int MAX_NODES = 250_000;

    private int nodes;
    private Plan best;

    /**
     * Начинает с копии плана без сделок. В рабочем плане условно продаёт все доступные лоты,
     * чтобы порядок обхода позиций не ограничивал финансирование покупок. Перебор определяет
     * итоговую сделку для каждой позиции. Условные продажи сами по себе в ответ не попадают.
     * <p>
     * Счётчик узлов и лучший план принадлежат одному запуску. Для каждой задачи сервис создаёт
     * новый экземпляр поиска.
     *
     * @param options доступные для торговли позиции
     * @param plan исходный план без сделок, используемый как рабочая память
     * @return лучший допустимый план по правилам {@link Plan#betterThan}
     * @throws SearchLimitExceededException если превышен лимит позиций или узлов поиска
     */
    Plan run(List<OptionDto> options, Plan plan) {
        if (plan.error().signum() == 0) {
            return plan;
        }
        if (options.size() > MAX_OPTIONS) {
            throw new SearchLimitExceededException();
        }
        best = plan.copy();
        // Временно продаём все разрешённые лоты. Покупки могут финансироваться продажами
        // даже тех позиций, которые идут позже в списке. Неполные лоты остаются на счёте.
        for (var option : options) {
            plan.set(option, option.sellable().negate());
        }
        visit(options, 0, plan);
        return best;
    }

    /**
     * Перебирает сделки для позиции с номером index. Предыдущие сделки уже выбраны,
     * а текущая и следующие позиции пока проданы в максимально допустимом объёме.
     * <p>
     * Например, при двух разрешённых к продаже лотах нижняя граница равна −2.
     * Если после условных продаж денег хватает на пять лотов, верхняя граница равна
     * {@code −2 + 5 = +3}. Два лота из пяти нужны для восстановления исходной позиции.
     * <p>
     * В листе дерева сравнивает полный план с лучшим. При возврате из рекурсии восстанавливает
     * нижнюю границу, чтобы следующая ветвь начала с того же бюджета. Если даже по одному
     * узлу на каждое значение диапазона не помещается в лимит, прерывает поиск заранее.
     */
    private void visit(List<OptionDto> options, int index, Plan plan) {
        if (++nodes > MAX_NODES) {
            throw new SearchLimitExceededException();
        }
        if (index == options.size()) {
            if (plan.betterThan(best)) {
                best = plan.copy();
            }
            return;
        }
        var option = options.get(index);
        var min = option.sellable().negate();
        var max = plan.cash.get(option.asset().budget()).divideToIntegralValue(option.cost()).add(min);
        if (max.subtract(min).compareTo(BigDecimal.valueOf(MAX_NODES - nodes)) >= 0) {
            throw new SearchLimitExceededException();
        }
        for (var count = min; count.compareTo(max) <= 0; count = count.add(ONE)) {
            plan.set(option, count);
            visit(options, index + 1, plan);
        }
        plan.set(option, min);
    }
}
