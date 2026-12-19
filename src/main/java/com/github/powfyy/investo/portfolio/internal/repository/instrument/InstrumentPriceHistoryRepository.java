package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentPriceHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentPriceHistoryRepository extends JpaRepository<InstrumentPriceHistoryEntity, Long> {
}
