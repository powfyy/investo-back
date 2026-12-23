package com.github.powfyy.investo.portfolio.internal.service;

import com.github.powfyy.investo.portfolio.api.rest.dto.*;
import com.github.powfyy.investo.portfolio.internal.entity.portfolio.CategoryInstrument;
import com.github.powfyy.investo.portfolio.internal.entity.portfolio.CategoryPosition;
import com.github.powfyy.investo.portfolio.internal.entity.portfolio.PortfolioCategoryEntity;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentRepository;
import com.github.powfyy.investo.portfolio.internal.repository.portfolio.PortfolioCategoryRepository;
import com.github.powfyy.investo.rebalancing.api.dto.InstrumentTargetDto;
import com.github.powfyy.investo.rebalancing.api.dto.PositionTargetDto;
import com.github.powfyy.investo.rebalancing.api.service.RebalancingService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

/**
 * Управляет деревьями стратегии независимо от фактических остатков и журнала операций.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final PortfolioService portfolios;
    private final ApplicationEventPublisher events;
    private final PortfolioCategoryRepository categories;
    private final InstrumentRepository instruments;
    private final RebalancingService rebalancing;

    public List<CategoryDto> list(UUID owner, UUID portfolioId) {
        portfolios.owned(owner, portfolioId);
        return categories.findAllByPortfolioIdOrderByNameAscIdAsc(portfolioId).stream().map(this::dto).toList();
    }

    public CategoryDto get(UUID owner, UUID portfolioId, UUID categoryId) {
        portfolios.owned(owner, portfolioId);
        return dto(category(portfolioId, categoryId));
    }

    @Transactional
    public CategoryDto create(UUID owner, UUID portfolioId, CategoryCreateDto request) {
        portfolios.lock(owner, portfolioId);
        var category = new PortfolioCategoryEntity();
        category.setPortfolioId(portfolioId);
        category.setName(request.name().strip());
        category.setDescription(request.description());
        return dto(categories.save(category));
    }

    @Transactional
    public CategoryDto patch(UUID owner, UUID portfolioId, UUID categoryId, CategoryPatchDto request) {
        portfolios.lock(owner, portfolioId);
        var category = category(portfolioId, categoryId);
        request.getName().ifPresent(name -> category.setName(name.strip()));
        request.getDescription().ifPresent(category::setDescription);
        return dto(category);
    }

    @Transactional
    public void delete(UUID owner, UUID portfolioId, UUID categoryId) {
        portfolios.lock(owner, portfolioId);
        categories.delete(category(portfolioId, categoryId));
    }

    /**
     * Загружает позиции и инструменты из одного согласованного снимка БД.
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CategoryTreeDto positions(UUID owner, UUID portfolioId, UUID categoryId) {
        portfolios.owned(owner, portfolioId);
        return tree(category(portfolioId, categoryId));
    }

    /**
     * Проверяет итоговое дерево целиком. Это позволяет одновременно перенести инструменты
     * и перераспределить доли между соседями без сохранения промежуточного состояния.
     */
    @Transactional
    public CategoryTreeDto replace(UUID owner, UUID portfolioId, UUID categoryId, CategoryTreeDto request) {
        portfolios.lock(owner, portfolioId);
        var category = category(portfolioId, categoryId);
        try {
            rebalancing.validatePositions(targets(request));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }

        var positions = new ArrayList<CategoryPosition>();
        var assignments = new ArrayList<CategoryInstrument>();
        for (var p : request.positions()) {
            positions.add(new CategoryPosition(p.id(), p.parentId(), p.name().strip(), p.targetShare(), p.tolerance()));
            for (var i : p.instruments()) {
                assignments.add(new CategoryInstrument(p.id(), i.instrumentId(), i.targetShare()));
            }
        }
        var ids = assignments.stream().map(CategoryInstrument::instrumentId).toList();
        if (!ids.isEmpty() && instruments.countByIdIn(ids) != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Инструмент отсутствует в справочнике");
        }
        var added = new HashSet<>(ids);
        category.getInstruments().forEach(item -> added.remove(item.instrumentId()));
        if (!added.isEmpty()) {
            events.publishEvent(new InstrumentsAdded(added));
        }
        category.setPositions(positions);
        category.setInstruments(assignments);
        return tree(category);
    }

    /**
     * Все деревья принадлежат одному проверенному портфелю. Пустые категории ещё не задают стратегию.
     */
    Map<UUID, List<PositionTargetDto>> getStrategies(UUID owner, UUID portfolioId) {
        portfolios.owned(owner, portfolioId);
        var result = new LinkedHashMap<UUID, List<PositionTargetDto>>();
        for (var category : categories.findAllByPortfolioIdOrderByNameAscIdAsc(portfolioId)) {
            result.put(category.getId(), targets(tree(category)));
        }
        return result;
    }

    private List<PositionTargetDto> targets(CategoryTreeDto tree) {
        return tree.positions().stream().map(p -> new PositionTargetDto(p.id(), p.parentId(),
            p.targetShare(), p.instruments().stream()
            .map(i -> new InstrumentTargetDto(i.instrumentId(), i.targetShare())).toList())).toList();
    }

    private PortfolioCategoryEntity category(UUID portfolioId, UUID categoryId) {
        return categories.findByIdAndPortfolioId(categoryId, portfolioId).orElseThrow(PortfolioService::missing);
    }

    private CategoryDto dto(PortfolioCategoryEntity category) {
        return new CategoryDto(category.getId(), category.getName(), category.getDescription());
    }

    private CategoryTreeDto tree(PortfolioCategoryEntity category) {
        var byPosition = new HashMap<UUID, List<CategoryInstrumentDto>>();
        for (var item : category.getInstruments()) {
            byPosition.computeIfAbsent(item.positionId(), key -> new ArrayList<>())
                .add(new CategoryInstrumentDto(item.instrumentId(), item.targetShare()));
        }
        return new CategoryTreeDto(category.getPositions().stream().map(p ->
            new CategoryPositionDto(p.id(), p.parentId(), p.name(), p.targetShare(), p.tolerance(),
                byPosition.getOrDefault(p.id(), List.of()))).toList());
    }
}
