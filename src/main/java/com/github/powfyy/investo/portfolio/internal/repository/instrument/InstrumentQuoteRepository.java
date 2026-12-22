package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentQuoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Set;

/**
 * Последние котировки инструментов по режимам торгов.
 */
public interface InstrumentQuoteRepository extends JpaRepository<InstrumentQuoteEntity, Long> {

    /**
     * Выбирает котировки активных режимов с известной ценой последней сделки.
     * Для оценки каждого инструмента используется первая из его строк в результате.
     *
     * @param ids идентификаторы инструментов
     * @return котировки с приоритетом основного режима, затем более свежей цены
     */
    @Query("""
        select q from InstrumentQuoteEntity q join fetch q.listing l join fetch l.instrument
        where l.instrument.id in :ids and l.active = true and q.lastPrice is not null
        order by l.isPrimary desc, q.quoteTime desc, q.id
        """)
    List<InstrumentQuoteEntity> latestFor(Set<Long> ids);
}
