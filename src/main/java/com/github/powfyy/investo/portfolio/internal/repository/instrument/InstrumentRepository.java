package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Поиск инструментов в локальном справочнике.
 */
public interface InstrumentRepository extends JpaRepository<InstrumentEntity, Long> {

    long countByIdIn(List<Long> ids);

    /**
     * Ищет активные инструменты по названию, тикеру или ISIN без учёта регистра.
     *
     * @param query фрагмент поисковой строки
     * @param pageable номер и размер страницы
     * @return совпадения с приоритетом точного совпадения тикера
     */
    @Query("""
        select i from InstrumentEntity i where i.active = true and
            (locate(lower(:query), lower(i.name)) > 0 or locate(lower(:query), lower(i.ticker)) > 0
            or locate(lower(:query), lower(i.isin)) > 0)
        order by case when lower(i.ticker) = lower(:query) then 0 else 1 end, i.ticker, i.id
        """)
    List<InstrumentEntity> search(String query, org.springframework.data.domain.Pageable pageable);
}
