package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentDividendEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentDividendRepository extends JpaRepository<InstrumentDividendEntity, Long> {
}
