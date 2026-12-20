package com.github.powfyy.investo.portfolio.internal.marketdata;

import com.github.powfyy.investo.IntegrationTest;
import com.github.powfyy.investo.portfolio.internal.job.marketdata.MarketDataJob;
import com.sun.net.httpserver.HttpServer;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Проверяет повторную загрузку справочника и курсов через локальный HTTP-сервер и PostgreSQL.
 */
@SpringBootTest(properties = {"market-data.enabled=true", "market-data.initial-delay=1h"})
@Transactional
class MarketDataTest extends IntegrationTest {

    private static HttpServer server;
    private static int lot = 10;

    @Autowired
    private MarketDataJob jobs;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private EntityManager entityManager;

    @DynamicPropertySource
    static void sources(DynamicPropertyRegistry registry) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            var uri = exchange.getRequestURI();
            boolean xml = uri.getPath().endsWith(".asp");
            String body = switch (uri.getPath()) {
                case "/scripts/XML_daily.asp" -> """
                    <ValCurs Date="01.01.1990"><Valute><CharCode>CNY</CharCode>
                    <Nominal>100</Nominal><Value>1234,56</Value></Valute></ValCurs>
                    """;
                case "/statistics/engines/currency/markets/selt/rates.json" -> """
                    {"wap_rates":{"columns":["shortname","price","nominal","tradedate"],"data":[
                    ["CNYRUB_TOM",12.3456789012,1,"1990-01-01"],["GLDRUB_TOM",123,1,"1990-01-01"]]}}
                    """;
                case "/securities.json" -> """
                    {"securities":{"columns":["secid","emitent_title","emitent_inn","primary_boardid"],"data":%s}}
                    """.formatted(uri.getQuery().contains("start=0")
                    ? "[[\"TESTF\",\"Фонд\",\"0000000000\",\"TQBR\"]]" : "[]");
                case "/engines/stock/markets/shares/securities.json" -> """
                    {"securities":{"columns":["SECID","BOARDID","SECNAME","ISIN","SECTYPE","LOTSIZE","MINSTEP",
                    "CURRENCYID","FACEUNIT","STATUS"],"data":[
                    ["TESTF","TQBR","Фонд","XX0000000001","J",%d,0.001,"SUR","CNY","A"],
                    ["TESTF","SMAL","Фонд","XX0000000001","J",1,null,"SUR","CNY","N"]]}}
                    """.formatted(lot);
                case "/engines/stock/markets/bonds/securities.json" -> """
                    {"securities":{"columns":["SECID","BOARDID","SECNAME","LOTSIZE","CURRENCYID","STATUS"],
                    "data":[["TESTB","TQCB","Облигация",1,"SUR","A"]]}}
                    """;
                default -> throw new IllegalArgumentException(uri.toString());
            };
            var bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", xml ? "application/xml" : "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (exchange) {
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        registry.add("market-data.moex-url", () -> url);
        registry.add("market-data.cbr-url", () -> url);
    }

    @AfterAll
    static void close() {
        server.stop(0);
    }

    @Test
    void refreshesLotsAndKeepsOneInstrumentAcrossBoards() {
        jobs.instruments();
        entityManager.flush();
        entityManager.clear();
        lot = 20;
        jobs.instruments();
        entityManager.flush();
        assertThat(jdbc.sql("""
            select count(distinct i.id) from instruments i join instrument_listings l on l.instrument_id=i.id
            join issuers e on e.id=i.issuer_id where i.ticker='TESTF' and i.type=3 and i.currency='CNY'
            and l.trading_currency='RUB' and e.name='Фонд' and i.active
            """).query(Integer.class).single()).isEqualTo(1);
        assertThat(jdbc.sql("""
            select lot_size from instrument_listings where sec_id='TESTF' and is_primary and active
            """).query(Integer.class).single()).isEqualTo(20);
    }

    @Test
    void keepsDailyRatesSeparateBySource() throws Exception {
        for (int i = 0; i < 2; i++) {
            jobs.exchangeRates();
            jobs.officialRates();
        }
        entityManager.flush();
        assertThat(jdbc.sql("""
            select rate::text from currency_rate_history where rate_date='1990-01-01'
            and quote_currency='RUB' and base_currency='CNY' order by source
            """).query(String.class).list()).containsExactly("12.3456000000", "12.3456789012");
    }
}
