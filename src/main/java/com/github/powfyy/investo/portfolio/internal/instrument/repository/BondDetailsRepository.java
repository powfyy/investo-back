package com.github.powfyy.investo.portfolio.internal.instrument.repository;

import com.github.powfyy.investo.portfolio.internal.instrument.entity.BondDetailsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BondDetailsRepository extends JpaRepository<BondDetailsEntity, Long> {
}
