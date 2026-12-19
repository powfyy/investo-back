package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentCouponEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentCouponRepository extends JpaRepository<InstrumentCouponEntity, Long> {
}
