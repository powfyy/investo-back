package com.github.powfyy.investo.portfolio.internal.service;

import com.github.powfyy.investo.portfolio.api.rest.dto.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

import static java.math.BigDecimal.ZERO;

/** Оценка сохранённой иерархии в рублях без повторного учёта вложенных активов. */
final class CategoryAnalysis {

    /**
     * Сначала собирает значения листьев. Когда все дети папки обработаны, передаёт
     * её сумму родителю. Порядок позиций в запросе и глубина дерева не влияют на обход.
     */
    static CategoryAnalysisDto calculate(UUID id, CategoryTreeDto tree, BigDecimal cash, Map<Long, BigDecimal> values) {
        var total = values.values().stream().reduce(cash, BigDecimal::add);
        var unassigned = new TreeSet<>(values.keySet());
        var amounts = new HashMap<UUID, BigDecimal>();
        var children = new HashMap<UUID, Integer>();
        var parents = new HashMap<UUID, UUID>();
        for (var position : tree.positions()) {
            var value = ZERO;
            for (var instrument : position.instruments()) {
                value = value.add(values.getOrDefault(instrument.instrumentId(), ZERO));
                unassigned.remove(instrument.instrumentId());
            }
            amounts.put(position.id(), value);
            if (position.parentId() != null) {
                parents.put(position.id(), position.parentId());
                children.merge(position.parentId(), 1, Integer::sum);
            }
        }
        var pending = new ArrayDeque<UUID>();
        amounts.keySet().stream().filter(key -> !children.containsKey(key)).forEach(pending::add);
        while (!pending.isEmpty()) {
            var key = pending.remove();
            var parent = parents.get(key);
            if (parent != null) {
                amounts.merge(parent, amounts.get(key), BigDecimal::add);
                if (children.merge(parent, -1, Integer::sum) == 0) {
                    pending.add(parent);
                }
            }
        }

        var positions = new ArrayList<PositionAnalysisDto>();
        for (var position : tree.positions()) {
            var value = amounts.get(position.id());
            var base = position.parentId() == null ? total : amounts.get(position.parentId());
            var actual = share(value, base);
            var deviation = actual == null ? null : actual.subtract(position.targetShare());
            // Проверяем строгую границу до округления долей для ответа.
            Boolean outside = actual == null ? null : value.subtract(base.multiply(position.targetShare())).abs()
                .compareTo(base.multiply(position.tolerance())) > 0;
            var instruments = position.instruments().stream().map(item -> {
                var cost = values.getOrDefault(item.instrumentId(), ZERO);
                var fraction = share(cost, value);
                var difference = fraction == null || item.targetShare() == null ? null : fraction.subtract(item.targetShare());
                return new InstrumentAnalysisDto(item.instrumentId(), cost, item.targetShare(), fraction, difference);
            }).toList();
            positions.add(new PositionAnalysisDto(position.id(), position.parentId(), position.name(), value,
                position.targetShare(), actual, deviation, position.tolerance(), outside, instruments));
        }
        return new CategoryAnalysisDto(id, total, cash, List.copyOf(unassigned), positions);
    }

    private static BigDecimal share(BigDecimal value, BigDecimal base) {
        return base.signum() == 0 ? null : value.divide(base, 12, RoundingMode.HALF_UP);
    }
}
