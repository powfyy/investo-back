package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentListingEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Режимы торгов для инструментов локального справочника.
 */
public interface InstrumentListingRepository extends JpaRepository<InstrumentListingEntity, Long> {

    /**
     * Загружает существующие листинги для сопоставления с данными биржи.
     *
     * @param exchange код биржи
     * @param engine код торговой системы
     * @return листинги всех рынков указанной торговой системы
     */
    List<InstrumentListingEntity> findByExchangeAndEngine(String exchange, String engine);

    /**
     * Возвращает действующие режимы торгов указанного инструмента.
     */
    List<InstrumentListingEntity> findByInstrumentIdAndActiveTrue(Long instrumentId);

    /** Учитываем и цели стратегии, для которых покупок пока не было. */
    @Query("""
        select l from InstrumentListingEntity l
        where l.exchange = 'MOEX' and l.engine = 'stock' and l.active = true
          and (l.instrument.id in (select a.instrument.id from PortfolioAssetEntity a where a.quantity > 0)
            or l.instrument.id in (select i.instrumentId from PortfolioCategoryEntity c join c.instruments i))
        """)
    List<InstrumentListingEntity> trackedListings();
}
