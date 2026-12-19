package com.github.powfyy.investo.portfolio.internal.instrument.repository;

import com.github.powfyy.investo.portfolio.internal.instrument.entity.InstrumentPriceHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentPriceHistoryRepository extends JpaRepository<InstrumentPriceHistoryEntity, Long> {
}
