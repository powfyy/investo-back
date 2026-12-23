package com.github.powfyy.investo.rebalancing.internal.service;

import com.github.powfyy.investo.rebalancing.internal.dto.OptionDto;

import java.math.BigDecimal;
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
        // Сохраняем исходный план на случай, если поиск не найдет лучшего варианта
        Plan best = current.copy();
        BigDecimal initial = current.error();
        if (options.isEmpty() || initial.signum() == 0) {
            return best;
        }
        Random random = new Random(SEED);
        for (int step = STEPS; step > 0; step--) {
            // Выбираем случайную сделку. Положительное число лотов означает покупку, отрицательное — продажу
            OptionDto option = options.get(random.nextInt(options.size()));
            BigDecimal old = current.lots.getOrDefault(option, ZERO);
            BigDecimal gap = current.gaps.get(option.group());

            // Меняем сделку на один лот, отменяем её или подбираем ближайшее к цели число лотов
            BigDecimal change = switch (random.nextInt(4)) {
                case 0 -> ONE; // добавить один лот
                case 1 -> ONE.negate(); // убрать один лот
                case 2 -> old.negate(); // убрать сделку целиком
                default -> gap.divide(option.rub(), 0, RoundingMode.HALF_DOWN); // закрыть дефицит целиком этой сделкой
            };

            // Ограничиваем покупку свободными деньгами на этом счёте в валюте торгов
            BigDecimal available = current.cash.get(option.asset().budget());
            if (change.signum() > 0) {
                change = change.min(available.divide(option.cost(), 0, RoundingMode.DOWN));
            }

            // Учитываем уже запланированные лоты, чтобы итоговая продажа не превысила доступный остаток
            change = change.max(option.sellable().negate().subtract(old));
            BigDecimal next = old.add(change);
            if (change.signum() == 0) {
                continue;
            }

            // Меняется одна группа. Для ухудшения принимаем шаг с вероятностью exp(-delta / T).
            BigDecimal delta = gap.subtract(change.multiply(option.rub())).abs().subtract(gap.abs());
            if (delta.signum() > 0) {
                // С каждым шагом температура снижается, поэтому то же ухудшение принимается всё реже
                BigDecimal scaledTemperature = initial.multiply(valueOf(step));
                BigDecimal threshold = scaledTemperature.multiply(valueOf(random.nextExponential()));
                if (delta.multiply(valueOf(STEPS)).compareTo(threshold) > 0) {
                    continue;
                }
            }

            // Принятый шаг меняет рабочий план. Лучший план храним отдельно от временных ухудшений
            current.set(option, next);
            if (current.betterThan(best)) {
                best = current.copy();
            }
        }
        return best;
    }
}
