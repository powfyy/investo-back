package com.github.powfyy.investo.portfolio.internal.repository.instrument;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.CurrencyRateHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Optional;

/**
 * История курсов валют по датам и источникам.
 */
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

    /**
     * Ищет последний известный курс к рублю на дату оценки или ранее.
     * При совпадении дат выбирает первый источник в алфавитном порядке кодов.
     *
     * @param code код исходной валюты
     * @param date дата оценки включительно
     * @return рублёвый курс единицы валюты или пустой результат при отсутствии данных
     */
    @Query("""
        select r from CurrencyRateHistoryEntity r
        where r.baseCurrency = :code and r.quoteCurrency = 'RUB' and r.rateDate <= :date
        order by r.rateDate desc, r.source asc limit 1
        """)
    Optional<CurrencyRateHistoryEntity> latestRubRate(String code, LocalDate date);
}
