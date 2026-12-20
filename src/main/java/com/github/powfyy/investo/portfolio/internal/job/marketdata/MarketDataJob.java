package com.github.powfyy.investo.portfolio.internal.job.marketdata;

import com.github.powfyy.investo.portfolio.internal.integration.CbrClient;
import com.github.powfyy.investo.portfolio.internal.integration.MoexClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Фоновые задачи обновления справочника и курсов при {@code market-data.enabled=true}.
 * Интервалы отсчитываются от завершения предыдущего запуска каждой задачи.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "market-data.enabled", havingValue = "true")
public class MarketDataJob {

    private final MoexClient moex;
    private final CbrClient cbr;
    private final MarketDataStore store;

    /**
     * Загружает справочник MOEX до начала транзакции записи в базу.
     */
    @Scheduled(initialDelayString = "${market-data.initial-delay:0}", fixedDelayString = "${market-data.directory-delay}")
    public void instruments() {
        var entries = MoexDirectory.load(moex);
        store.saveDirectory(entries);
        log.info("Imported {} MOEX listings", entries.size());
    }

    /**
     * Сохраняет биржевые курсы к рублю на дату торгов с источником {@code MOEX}.
     */
    @Scheduled(initialDelayString = "${market-data.initial-delay:0}", fixedDelayString = "${market-data.rates-delay}")
    public void exchangeRates() {
        var rates = CurrencyRate.fromMoex(moex.rates().wap_rates());
        store.saveRates("MOEX", rates);
        log.info("Imported {} MOEX rates", rates.size());
    }

    /**
     * Сохраняет официальные курсы на дату из документа Банка России с источником {@code CBR}.
     *
     * @throws Exception если не удалось настроить XML-парсер или прочитать документ
     */
    @Scheduled(initialDelayString = "${market-data.initial-delay:0}", fixedDelayString = "${market-data.rates-delay}")
    public void officialRates() throws Exception {
        var rates = CurrencyRate.fromCbr(cbr.daily());
        store.saveRates("CBR", rates);
        log.info("Imported {} CBR rates", rates.size());
    }
}
