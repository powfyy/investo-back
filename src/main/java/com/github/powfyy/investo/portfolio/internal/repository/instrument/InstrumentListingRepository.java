package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentListingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentListingRepository extends JpaRepository<InstrumentListingEntity, Long> {
}
