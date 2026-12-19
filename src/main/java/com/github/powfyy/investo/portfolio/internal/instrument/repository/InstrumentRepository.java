package com.github.powfyy.investo.portfolio.internal.instrument.repository;

import com.github.powfyy.investo.portfolio.internal.instrument.entity.InstrumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentRepository extends JpaRepository<InstrumentEntity, Long> {
}
