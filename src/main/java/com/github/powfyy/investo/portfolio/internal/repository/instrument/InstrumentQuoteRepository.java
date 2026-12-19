package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentQuoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentQuoteRepository extends JpaRepository<InstrumentQuoteEntity, Long> {
}
