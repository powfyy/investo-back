package com.github.powfyy.investo.rebalancing.internal.service;

import com.github.powfyy.investo.rebalancing.internal.dto.OptionDto;

import java.math.RoundingMode;
import java.util.List;
import java.util.Random;

import static java.math.BigDecimal.*;

/**
 * Имитация отжига с линейным охлаждением. Начальный план сохраняется как лучший,
 * поэтому временные ухудшения не ухудшат итоговую рекомендацию. Фиксированное начальное
 * значение генератора воспроизводит поиск при том же порядке позиций.
 */
final class AnnealingSearch {

    private static final int STEPS = 4096;
    private static final long SEED = 42;

    /**
     * На каждом шаге выбирает одну позицию и один из четырёх вариантов изменения сделки.
     * Можно добавить лот, убрать лот, отменить сделку или попытаться закрыть дефицит группы.
     * Шаг ограничивается доступными деньгами и числом лотов, разрешённых к продаже.
     * <p>
     * Изменение ошибки Δ вычисляется только для затронутой группы. При {@code Δ <= 0}
     * переход принимается всегда. Для ухудшения вероятность равна {@code exp(−Δ / T)},
     * где {@code T = начальная ошибка × step / STEPS}. Счётчик step убывает.
     * Если E имеет стандартное экспоненциальное распределение, условие {@code Δ <= T × E}
     * даёт ту же вероятность. В коде обе части умножены на STEPS, чтобы избежать деления.
     *
     * @param options доступные для торговли позиции
     * @param current рабочий план, который изменяется в ходе поиска
     * @return копия лучшего плана по правилам {@link Plan#betterThan}
     */
    public static Plan run(List<OptionDto> options, Plan current) {
        var best = current.copy();
        var initial = current.error();
        if (options.isEmpty() || initial.signum() == 0) {
            return best;
        }
        var random = new Random(SEED);
        for (int step = STEPS; step > 0; step--) {
            var option = options.get(random.nextInt(options.size()));
            var old = current.lots.getOrDefault(option, ZERO);
            var gap = current.gaps.get(option.group());
            var change = switch (random.nextInt(4)) {
                case 0 -> ONE;
                case 1 -> ONE.negate();
                case 2 -> old.negate();
                default -> gap.divide(option.rub(), 0, RoundingMode.HALF_DOWN);
            };
            var available = current.cash.get(option.asset().budget());
            if (change.signum() > 0) {
                change = change.min(available.divide(option.cost(), 0, RoundingMode.DOWN));
            }
            change = change.max(option.sellable().negate().subtract(old));
            var next = old.add(change);
            if (change.signum() == 0) {
                continue;
            }

            // Меняется одна группа. Для ухудшения принимаем шаг с вероятностью exp(-delta / T).
            // Случайная величина безразмерна, денежные величины сравниваем в BigDecimal.
            var delta = gap.subtract(change.multiply(option.rub())).abs().subtract(gap.abs());
            if (delta.signum() > 0) {
                var scaledTemperature = initial.multiply(valueOf(step));
                var threshold = scaledTemperature.multiply(valueOf(random.nextExponential()));
                if (delta.multiply(valueOf(STEPS)).compareTo(threshold) > 0) {
                    continue;
                }
            }
            current.set(option, next);
            if (current.betterThan(best)) {
                best = current.copy();
            }
        }
        return best;
    }
}
