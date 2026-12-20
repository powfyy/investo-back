package com.github.powfyy.investo.portfolio.internal.job.marketdata;

import com.github.powfyy.investo.portfolio.internal.entity.enumeration.InstrumentType;
import com.github.powfyy.investo.portfolio.internal.integration.MoexClient;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Параметры одного инструмента в конкретном режиме торгов MOEX.
 *
 * @param market          код рынка
 * @param board           код режима торгов (BOARDID)
 * @param ticker          код инструмента (SECID)
 * @param isin            международный идентификатор бумаги
 * @param name            полное название инструмента
 * @param shortName       краткое название инструмента
 * @param type            вид инструмента в локальном справочнике
 * @param currency        валюта номинала или валюта торгов при отсутствии номинала
 * @param tradingCurrency валюта торгов
 * @param lot             количество единиц инструмента в лоте
 * @param step            минимальный шаг цены, если указан
 * @param primary         признак основного режима торгов
 * @param active          признак доступности торгов в этом режиме
 * @param issuer          название эмитента, если известно
 * @param inn             ИНН эмитента, если известен
 */
public record MoexDirectory(String market, String board, String ticker, String isin, String name, String shortName,
                            InstrumentType type, String currency, String tradingCurrency, BigDecimal lot,
                            BigDecimal step,
                            boolean primary, boolean active, String issuer, String inn) {

    /**
     * Объединяет параметры торгов с данными эмитента и основным режимом по SECID.
     *
     * @param client клиент MOEX ISS
     * @return листинги акций, фондов и облигаций
     * @throws IllegalStateException    если рынок пуст или ISS повторяет страницу справочника
     * @throws IllegalArgumentException если размер лота некорректен
     */
    public static List<MoexDirectory> load(MoexClient client) {
        List<MoexDirectory> entries = new ArrayList<>();
        for (String market : List.of("shares", "bonds")) {
            var listings = client.listings(market).securities().rows();
            if (listings.isEmpty()) {
                throw new IllegalStateException("Empty MOEX market " + market);
            }
            var directory = directory(client, market);
            for (var row : listings) {
                String ticker = row.get("SECID");
                String board = row.get("BOARDID");
                var info = directory.getOrDefault(ticker, Map.of());
                String trading = currency(row.get("CURRENCYID"));
                String face = row.get("FACEUNIT");
                var lot = new BigDecimal(row.get("LOTSIZE"));
                if (lot.signum() <= 0) {
                    throw new IllegalArgumentException("Invalid lot for " + ticker);
                }
                entries.add(new MoexDirectory(market, board, ticker, row.get("ISIN"), row.get("SECNAME"),
                    row.get("SHORTNAME"), type(market, row.get("SECTYPE")),
                    face == null ? trading : currency(face), trading, lot,
                    row.get("MINSTEP") == null ? null : new BigDecimal(row.get("MINSTEP")),
                    board.equals(info.get("primary_boardid")), "A".equals(row.get("STATUS")),
                    info.get("emitent_title"), info.get("emitent_inn")));
            }
        }
        return entries;
    }

    private static Map<String, Map<String, String>> directory(MoexClient client, String market) {
        Map<String, Map<String, String>> result = new HashMap<>();
        int start = 0;
        while (true) {
            var page = client.directory(market, start).securities().rows();
            if (page.isEmpty()) {
                return result;
            }
            int previous = result.size();
            page.forEach(row -> result.put(row.get("secid"), row));
            if (result.size() == previous) {
                throw new IllegalStateException("Repeated MOEX page at " + start);
            }
            start += page.size();
        }
    }

    private static InstrumentType type(String market, String secType) {
        if ("bonds".equals(market)) {
            return InstrumentType.BOND;
        }
        return switch (secType) {
            case "9", "A", "B", "J" -> InstrumentType.FUND;
            default -> InstrumentType.STOCK;
        };
    }

    private static String currency(String code) {
        return "SUR".equals(code) ? "RUB" : code;
    }
}
