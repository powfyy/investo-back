package com.github.powfyy.investo.portfolio.internal.instrument.repository;

import com.github.powfyy.investo.portfolio.internal.instrument.entity.InstrumentCouponEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstrumentCouponRepository extends JpaRepository<InstrumentCouponEntity, Long> {
}
