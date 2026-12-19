package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentRepository extends JpaRepository<InstrumentEntity, Long> {
}
