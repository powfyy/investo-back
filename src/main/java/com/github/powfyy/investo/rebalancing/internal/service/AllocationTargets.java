package com.github.powfyy.investo.rebalancing.internal.service;

import com.github.powfyy.investo.rebalancing.api.dto.PositionTargetDto;

import java.math.BigDecimal;
import java.util.*;

import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.ZERO;

/**
 * Переводит дерево одной категории в непересекающиеся цели относительно всего портфеля.
 * Для позиции с долей 35% и инструмента с долей 60% получаем цель 21% портфеля.
 * Остальные инструменты без своих целей вместе получают 14% без ограничений внутри группы.
 * Папки повторно в ошибку не входят, поэтому добавление промежуточной папки с долей 100%
 * не меняет вес ветви при поиске.
 */
final class AllocationTargets {

    private final Map<Long, Integer> groups = new HashMap<>();
    private final List<BigDecimal> shares = new ArrayList<>();

    /**
     * Обходит дерево от корней без рекурсии. В очередь попадают только достижимые узлы.
     * При уникальных идентификаторах и одном родителе недостижимый узел означает
     * разрыв связи с родителем или цикл.
     */
    AllocationTargets(List<PositionTargetDto> positions) {
        var children = new HashMap<UUID, List<PositionTargetDto>>();
        var ids = new HashSet<UUID>();
        for (var position : positions) {
            if (!ids.add(position.id())) {
                throw new IllegalArgumentException("Повтор позиции в категории");
            }
            children.computeIfAbsent(position.parentId(), key -> new ArrayList<>()).add(position);
        }
        var pending = new ArrayDeque<PositionTargetDto>();
        var global = new HashMap<UUID, BigDecimal>();
        for (var siblings : children.values()) {
            var sum = siblings.stream().map(PositionTargetDto::targetShare).reduce(ZERO, BigDecimal::add);
            if (sum.compareTo(ONE) != 0) {
                throw new IllegalArgumentException("Сумма долей позиций одного родителя должна равняться единице");
            }
        }
        pending.addAll(children.getOrDefault(null, List.of()));
        while (!pending.isEmpty()) {
            var position = pending.remove();
            var share = global.getOrDefault(position.parentId(), ONE).multiply(position.targetShare());
            global.put(position.id(), share);
            if (children.containsKey(position.id())) {
                if (!position.instruments().isEmpty()) {
                    throw new IllegalArgumentException("Папка не может содержать инструменты напрямую");
                }
                pending.addAll(children.get(position.id()));
            } else {
                addLeaf(position, share);
            }
        }
        if (global.size() != positions.size()) {
            throw new IllegalArgumentException("Цикл или отсутствующий родитель позиции");
        }
    }

    /** Явные цели выделяются отдельно. Свободный остаток может быть нулевым. */
    private void addLeaf(PositionTargetDto position, BigDecimal share) {
        if (position.instruments().isEmpty()) {
            // Цель пустой позиции сохраняется, хотя закрыть её дефицит пока нечем.
            shares.add(share);
            return;
        }
        var remainder = ONE;
        var free = new ArrayList<Long>();
        for (var instrument : position.instruments()) {
            if (instrument.targetShare() == null) {
                free.add(instrument.instrumentId());
            } else {
                remainder = remainder.subtract(instrument.targetShare());
                assign(instrument.instrumentId(), shares.size());
                shares.add(share.multiply(instrument.targetShare()));
            }
        }
        if (remainder.signum() < 0) {
            throw new IllegalArgumentException("Сумма целей инструментов превышает единицу");
        }
        if (free.isEmpty() && remainder.signum() != 0) {
            throw new IllegalArgumentException("Сумма целей всех инструментов должна равняться единице");
        }
        if (!free.isEmpty()) {
            free.forEach(id -> assign(id, shares.size()));
            shares.add(share.multiply(remainder));
        }
    }

    private void assign(long instrumentId, int group) {
        if (groups.putIfAbsent(instrumentId, group) != null) {
            throw new IllegalArgumentException("Инструмент повторяется в одной категории");
        }
    }

    int group(long instrumentId) {
        var group = groups.get(instrumentId);
        if (group == null) {
            throw new IllegalArgumentException("Для инструмента не задана позиция в выбранной категории");
        }
        return group;
    }

    /** Инструменты с ненулевой стоимостью до или после сделок должны входить в классификацию. */
    List<Long> missingInstruments(Map<Long, BigDecimal> before, Map<Long, BigDecimal> after) {
        return before.keySet().stream()
            .filter(id -> !groups.containsKey(id))
            .filter(id -> before.get(id).signum() != 0 || after.get(id).signum() != 0)
            .sorted().toList();
    }

    /** Вычитает из рублёвых целей стоимость всех активов соответствующих групп. */
    List<BigDecimal> gaps(BigDecimal total, Map<Long, BigDecimal> instruments) {
        var values = new HashMap<Integer, BigDecimal>();
        instruments.forEach((id, amount) -> {
            if (amount.signum() != 0) {
                values.merge(group(id), amount, BigDecimal::add);
            }
        });
        var gaps = new ArrayList<BigDecimal>();
        for (var share : shares) {
            gaps.add(total.multiply(share).subtract(values.getOrDefault(gaps.size(), ZERO)));
        }
        return gaps;
    }
}
