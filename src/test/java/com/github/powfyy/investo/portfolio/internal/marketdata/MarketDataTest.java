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
    private static volatile String last;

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
            String body = uri.getQuery() != null && uri.getQuery().contains("securities=TEST")
                && !uri.getQuery().contains("iss.only") ? """
                {"dataversion":{"data":[[1]]},"securities":{"columns":["SECID","BOARDID","FACEVALUE","ACCRUEDINT"],"data":[
                    ["TESTB","TQCB",1000,4.28],["TESTF","TQBR",null,null],["TESTF","SMAL",null,null]]},
                 "marketdata":{"columns":["BOARDID","SECID","LAST","SYSTIME"],"data":[
                    ["SMAL","TESTF",999,"2026-12-23 13:15:00"],["TQBR","TESTF",%s,"2026-12-23 13:%s:00"],
                    ["TQCB","TESTB",49.168,"2026-12-23 13:15:00"]]}}
                """.formatted(last, "100".equals(last) ? "15" : "16") : switch (uri.getPath()) {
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
    void refreshesHeldAndTargetOnlyQuotesAndKeepsLastTrade() {
        jobs.instruments();
        entityManager.flush();
        jobs.quotes();
        entityManager.flush();
        assertThat(jdbc.sql("select count(*) from instrument_quotes").query(Integer.class).single()).isZero();

        jdbc.sql("""
            with u as (
                insert into users(id, email, password_hash, default_currency, timezone, active, created_date, last_modified_date)
                values (gen_random_uuid(), 'quotes@example.org', 'disabled', 'RUB', 'UTC', true, now(), now()) returning id
            ), p as (
                insert into portfolios(id, owner_id, name, main_currency, archived, created_date, last_modified_date)
                select gen_random_uuid(), id, 'Test', 'RUB', false, now(), now() from u returning id
            ), a as (
                insert into portfolio_accounts(id, portfolio_id, name, archived, created_date, last_modified_date)
                select gen_random_uuid(), id, 'Test', false, now(), now() from p returning id
            ), holdings as (
                insert into portfolio_assets(id, account_id, instrument_id, quantity, average_purchase_price, cost_basis,
                    version, created_date, last_modified_date)
                select gen_random_uuid(), a.id, i.id, 1, 10, 10, 0, now(), now() from a, instruments i where ticker='TESTF'
            ), c as (
                insert into portfolio_categories(id, portfolio_id, name, created_date, last_modified_date)
                select gen_random_uuid(), id, 'Test', now(), now() from p returning id
            ), pos as (
                insert into category_positions(category_id, id, sort_index, name, target_share, tolerance)
                select id, gen_random_uuid(), 0, 'Bonds', 1, 0 from c returning category_id, id
            )
            insert into category_instruments(category_id, position_id, instrument_id)
            select pos.category_id, pos.id, i.id from pos, instruments i where ticker='TESTB'
            """).update();
        for (String price : new String[]{"100", "101.25", "null", "100"}) {
            last = price;
            jobs.quotes();
            entityManager.flush();
            entityManager.clear();
        }
        assertThat(jdbc.sql("""
            select l.board_id from instrument_quotes q join instrument_listings l on l.id=q.listing_id
            where (q.last_price=101.25 and q.quote_time='2026-12-23 10:16:00+00')
               or (q.last_price=49.168 and q.face_value=1000 and q.accrued_interest=4.28)
            """).query(String.class).list()).containsExactlyInAnyOrder("TQBR", "TQCB");
        assertThat(jdbc.sql("select count(*) from instrument_quotes").query(Integer.class).single()).isEqualTo(2);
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
