package com.github.powfyy.investo.portfolio.internal.instrument.repository;

import com.github.powfyy.investo.portfolio.internal.instrument.entity.CurrencyRateHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CurrencyRateHistoryRepository extends JpaRepository<CurrencyRateHistoryEntity, Long> {
}
