package com.github.powfyy.investo.portfolio.internal.entity.portfolio;

import com.github.powfyy.investo.common.api.AuditedEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Независимая классификация портфеля. Дерево и назначения инструментов сохраняются
 * как части одной категории. Идентификаторы позиций уникальны внутри категории.
 */
@Getter
@Setter
@Entity
@Table(name = "portfolio_categories")
public class PortfolioCategoryEntity extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "portfolio_id", nullable = false)
    private UUID portfolioId;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @ElementCollection
    @CollectionTable(name = "category_positions", joinColumns = @JoinColumn(name = "category_id"))
    @OrderColumn(name = "sort_index")
    private List<CategoryPosition> positions = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "category_instruments", joinColumns = @JoinColumn(name = "category_id"))
    @OrderBy("instrumentId")
    private List<CategoryInstrument> instruments = new ArrayList<>();
}
