package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.CurrencyRateHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface CurrencyRateHistoryRepository extends JpaRepository<CurrencyRateHistoryEntity, Long> {

    /**
     * Ищет курс валютной пары на дату у конкретного источника.
     *
     * @param baseCurrency код базовой валюты
     * @param quoteCurrency код валюты котировки
     * @param rateDate дата действия курса
     * @param source код источника
     * @return сохранённый курс или пустой результат при первой загрузке
     */
    Optional<CurrencyRateHistoryEntity> findByBaseCurrencyAndQuoteCurrencyAndRateDateAndSource(
        String baseCurrency, String quoteCurrency, LocalDate rateDate, String source);
}
