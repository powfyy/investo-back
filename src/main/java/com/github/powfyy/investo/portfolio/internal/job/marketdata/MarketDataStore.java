package com.github.powfyy.investo.portfolio.internal.job.marketdata;

import com.github.powfyy.investo.portfolio.internal.entity.instrument.CurrencyRateHistoryEntity;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentEntity;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentListingEntity;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentQuoteEntity;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.IssuerEntity;
import com.github.powfyy.investo.portfolio.internal.integration.MoexClient;
import com.github.powfyy.investo.portfolio.internal.integration.MoexQuotes;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.CurrencyRateHistoryRepository;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentListingRepository;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentQuoteRepository;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentRepository;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.IssuerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Сохраняет подготовленные рыночные данные в отдельной транзакции для каждой загрузки.
 */
@Service
@RequiredArgsConstructor
public class MarketDataStore {

    private final InstrumentRepository instruments;
    private final InstrumentListingRepository listings;
    private final IssuerRepository issuers;
    private final CurrencyRateHistoryRepository rates;
    private final InstrumentQuoteRepository quotes;

    private static final DateTimeFormatter ISS_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");

    /** Сохраняет только полные котировки, пригодные для оценки, без подмены LAST ценой покупки. */
    @Transactional
    public int saveQuotes(List<InstrumentListingEntity> tracked, MoexQuotes response) {
        var securities = index(response.securities());
        var marketData = index(response.marketdata());
        var current = new HashMap<Long, InstrumentQuoteEntity>();
        quotes.findAllById(tracked.stream().map(InstrumentListingEntity::getId).toList())
            .forEach(q -> current.put(q.getId(), q));

        int updated = 0;
        for (var listing : tracked) {
            var key = new BoardKey(listing.getSecId(), listing.getBoardId());
            var security = securities.get(key);
            var row = marketData.get(key);
            if (security == null || row == null || row.get("SYSTIME") == null) {
                continue;
            }
            var last = decimal(row, "LAST");
            var face = decimal(security, "FACEVALUE");
            var accrued = decimal(security, "ACCRUEDINT");
            if (last == null || last.signum() <= 0 || ("bonds".equals(listing.getMarket())
                && (face == null || face.signum() <= 0 || accrued == null))) {
                continue;
            }
            var time = LocalDateTime.parse(row.get("SYSTIME"), ISS_TIME).atZone(MOSCOW).toInstant();
            var quote = current.get(listing.getId());
            if (quote == null) {
                quote = new InstrumentQuoteEntity();
                quote.setListing(listings.getReferenceById(listing.getId()));
            } else if (!time.isAfter(quote.getQuoteTime())) {
                continue;
            }
            quote.setQuoteTime(time);
            quote.setLastPrice(last);
            quote.setPreviousClosePrice(decimal(security, "PREVPRICE"));
            quote.setFaceValue(face);
            quote.setAccruedInterest(accrued);
            quote.setBid(decimal(row, "BID"));
            quote.setAsk(decimal(row, "OFFER"));
            quotes.save(quote);
            updated++;
        }
        return updated;
    }

    private record BoardKey(String ticker, String board) {}

    private static Map<BoardKey, Map<String, String>> index(MoexClient.Table table) {
        var result = new HashMap<BoardKey, Map<String, String>>();
        for (var row : table.rows()) {
            result.put(new BoardKey(row.get("SECID"), row.get("BOARDID")), row);
        }
        return result;
    }

    private static BigDecimal decimal(Map<String, String> row, String column) {
        var value = row.get(column);
        return value == null ? null : new BigDecimal(value);
    }

    /**
     * Сопоставляет бумаги по ISIN, а при его отсутствии по тикеру. Для каждого режима
     * торгов сохраняет отдельный листинг. Бумага активна, если доступен хотя бы один
     * из загруженных режимов.
     *
     * @param entries листинги MOEX с данными эмитентов
     */
    @Transactional
    public void saveDirectory(List<MoexDirectory> entries) {
        Map<String, IssuerEntity> byIssuer = new HashMap<>();
        issuers.findAll().forEach(i -> byIssuer.put(issuerKey(i.getInn(), i.getName()), i));
        Map<String, InstrumentEntity> bySecurity = new HashMap<>();
        instruments.findAll().forEach(i -> bySecurity.put(securityKey(i.getIsin(), i.getTicker()), i));
        Map<ListingKey, InstrumentListingEntity> byListing = new HashMap<>();
        listings.findByExchangeAndEngine("MOEX", "stock").forEach(l ->
            byListing.put(new ListingKey(l.getMarket(), l.getBoardId(), l.getSecId()), l));

        Map<InstrumentEntity, Boolean> active = new HashMap<>();
        for (var entry : entries) {
            var key = new ListingKey(entry.market(), entry.board(), entry.ticker());
            var listing = byListing.computeIfAbsent(key, k -> new InstrumentListingEntity());
            String security = securityKey(entry.isin(), entry.ticker());
            var instrument = bySecurity.get(security);
            if (instrument == null) {
                instrument = listing.getInstrument();
                if (instrument != null && instrument.getIsin() != null && entry.isin() != null
                    && !instrument.getIsin().equals(entry.isin())) {
                    throw new IllegalStateException("MOEX changed ISIN for " + key);
                }
                if (instrument == null) {
                    instrument = new InstrumentEntity();
                }
                bySecurity.put(security, instrument);
            }
            active.merge(instrument, entry.active(), Boolean::logicalOr);
            instrument.setTicker(entry.ticker());
            if (entry.isin() != null) {
                instrument.setIsin(entry.isin());
            }
            instrument.setName(entry.name());
            instrument.setShortName(entry.shortName());
            instrument.setCurrency(entry.currency());
            instrument.setType(entry.type());
            if (entry.issuer() != null && !entry.issuer().isBlank()) {
                String issuerKey = issuerKey(entry.inn(), entry.issuer());
                var issuer = byIssuer.computeIfAbsent(issuerKey, k -> new IssuerEntity());
                issuer.setName(entry.issuer());
                issuer.setInn(entry.inn());
                if (issuer.getId() == null) {
                    issuers.save(issuer);
                }
                instrument.setIssuer(issuer);
            }
            if (instrument.getId() == null) {
                instruments.save(instrument);
            }
            listing.setInstrument(instrument);
            listing.setExchange("MOEX");
            listing.setEngine("stock");
            listing.setMarket(entry.market());
            listing.setSecId(entry.ticker());
            listing.setBoardId(entry.board());
            listing.setLotSize(entry.lot());
            listing.setMinPriceStep(entry.step());
            listing.setTradingCurrency(entry.tradingCurrency());
            listing.setPrimary(entry.primary());
            listing.setActive(entry.active());
            if (listing.getId() == null) {
                listings.save(listing);
            }
        }
        active.forEach(InstrumentEntity::setActive);
    }

    private record ListingKey(String market, String board, String ticker) {}

    private static String issuerKey(String inn, String name) {
        return inn == null || inn.isBlank() ? name : inn;
    }

    private static String securityKey(String isin, String ticker) {
        return isin == null || isin.isBlank() ? ticker : isin;
    }

    /**
     * Добавляет или обновляет курс к рублю по валюте, дате и источнику.
     *
     * @param source код источника курса
     * @param values курсы за одну единицу валюты
     */
    @Transactional
    public void saveRates(String source, List<CurrencyRate> values) {
        for (var value : values) {
            var rate = rates.findByBaseCurrencyAndQuoteCurrencyAndRateDateAndSource(
                value.currency(), "RUB", value.date(), source).orElseGet(CurrencyRateHistoryEntity::new);
            rate.setBaseCurrency(value.currency());
            rate.setQuoteCurrency("RUB");
            rate.setRateDate(value.date());
            rate.setSource(source);
            rate.setRate(value.value());
            rates.save(rate);
        }
    }
}
