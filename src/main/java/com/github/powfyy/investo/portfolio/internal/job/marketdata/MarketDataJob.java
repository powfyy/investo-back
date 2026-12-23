package com.github.powfyy.investo.portfolio.internal.job.marketdata;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentListingEntity;
import com.github.powfyy.investo.portfolio.internal.integration.CbrClient;
import com.github.powfyy.investo.portfolio.internal.integration.MoexClient;
import com.github.powfyy.investo.portfolio.internal.integration.MoexQuotes;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentListingRepository;
import com.github.powfyy.investo.portfolio.internal.service.InstrumentsAdded;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/**
 * Фоновые задачи обновления справочника, котировок и курсов при {@code market-data.enabled=true}.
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
    private final InstrumentListingRepository listings;
    private final AsyncTaskExecutor applicationTaskExecutor;

    private static final int QUOTE_BATCH_SIZE = 50;

    /** Один запрос на группу тикеров сразу для всех режимов торгов. */
    @Scheduled(initialDelayString = "${market-data.initial-delay:0}", fixedDelayString = "${market-data.quotes-delay}")
    public void quotes() {
        refresh(listings.trackedListings());
    }

    /**
     * После коммита даём первой котировке до двух секунд до ответа клиенту.
     * Загрузка идёт вне контекста завершённой транзакции и может закончиться позже.
     */
    @TransactionalEventListener
    public void onInstrumentsAdded(InstrumentsAdded event) {
        try {
            var task = applicationTaskExecutor.submit(() -> refresh(listings.missingQuotes(event.ids())));
            task.get(2, TimeUnit.SECONDS);
        } catch (TimeoutException ex) {
            log.info("Initial MOEX refresh continues in background for {}", event.ids());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | RuntimeException ex) {
            log.warn("Failed to request initial MOEX quotes for {}", event.ids(), ex);
        }
    }

    private void refresh(List<InstrumentListingEntity> selected) {
        var markets = selected.stream().collect(Collectors.groupingBy(
            InstrumentListingEntity::getMarket, Collectors.groupingBy(InstrumentListingEntity::getSecId)));
        markets.forEach((market, byTicker) -> {
            var tickers = byTicker.keySet().stream().sorted().toList();
            for (int i = 0; i < tickers.size(); i += QUOTE_BATCH_SIZE) {
                var batch = tickers.subList(i, Math.min(i + QUOTE_BATCH_SIZE, tickers.size()));
                try {
                    var response = moex.quotes(market, String.join(",", batch));
                    var tracked = batch.stream().flatMap(ticker -> byTicker.get(ticker).stream()).toList();
                    int updated = saveBatch(tracked, response);
                    log.info("Updated {} MOEX quotes for {} tickers on {}", updated, batch.size(), market);
                } catch (RuntimeException ex) {
                    log.error("Failed to refresh MOEX quotes for {} on {}", batch, market, ex);
                }
            }
        });
    }

    // Плановая и первоначальная загрузки могут одновременно получить первую цену одного листинга.
    private synchronized int saveBatch(List<InstrumentListingEntity> tracked,
                                       MoexQuotes response) {
        return store.saveQuotes(tracked, response);
    }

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
