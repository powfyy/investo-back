package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentListingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InstrumentListingRepository extends JpaRepository<InstrumentListingEntity, Long> {

    /**
     * Загружает существующие листинги для сопоставления с данными биржи.
     *
     * @param exchange код биржи
     * @param engine код торговой системы
     * @return листинги всех рынков указанной торговой системы
     */
    List<InstrumentListingEntity> findByExchangeAndEngine(String exchange, String engine);
}
