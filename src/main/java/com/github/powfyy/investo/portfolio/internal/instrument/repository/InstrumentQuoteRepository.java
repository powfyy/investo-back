package com.github.powfyy.investo.portfolio.internal.instrument.repository;

import com.github.powfyy.investo.portfolio.internal.instrument.entity.InstrumentQuoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentQuoteRepository extends JpaRepository<InstrumentQuoteEntity, Long> {
}
