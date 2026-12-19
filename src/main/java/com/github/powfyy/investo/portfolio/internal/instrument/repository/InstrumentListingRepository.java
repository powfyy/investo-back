package com.github.powfyy.investo.portfolio.internal.instrument.repository;

import com.github.powfyy.investo.portfolio.internal.instrument.entity.InstrumentListingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentListingRepository extends JpaRepository<InstrumentListingEntity, Long> {
}
