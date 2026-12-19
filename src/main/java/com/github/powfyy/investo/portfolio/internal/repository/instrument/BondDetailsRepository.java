package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.BondDetailsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BondDetailsRepository extends JpaRepository<BondDetailsEntity, Long> {
}
