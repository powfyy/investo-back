package com.github.powfyy.investo.portfolio.internal.instrument.repository;

import com.github.powfyy.investo.portfolio.internal.instrument.entity.InstrumentDividendEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentDividendRepository extends JpaRepository<InstrumentDividendEntity, Long> {
}
