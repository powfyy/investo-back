package com.github.powfyy.investo.portfolio;

import com.github.powfyy.investo.IntegrationTest;
import com.github.powfyy.investo.portfolio.internal.integration.MoexClient;
import com.github.powfyy.investo.portfolio.internal.integration.MoexQuotes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"market-data.enabled=true", "market-data.initial-delay=1h"})
@AutoConfigureMockMvc
class PortfolioApiTest extends IntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private JdbcTemplate db;
    @MockitoBean
    private JwtDecoder decoder;
    @MockitoBean
    private MoexClient moex;

    private final UUID owner = UUID.randomUUID();
    private String path;
    private String first;
    private Long stock;

    @BeforeEach
    void prepare() throws Exception {
        db.update("""
            insert into users(id, email, password_hash, default_currency, timezone, active, created_date, last_modified_date)
            values (?, ?, 'disabled', 'RUB', 'Europe/Moscow', true, now(), now())
            """, owner, owner + "@example.org");
        when(decoder.decode("owner")).thenReturn(token(owner));
        when(decoder.decode("other")).thenReturn(token(UUID.randomUUID()));
        path = "/portfolios/" + send(post("/portfolios"), """
            {"name":"Цель"}
            """, 201).get("id").asString();
        first = send(get(path + "/accounts"), "", 200).get(0).get("id").asString();
    }

    private Jwt token(UUID id) {
        return Jwt.withTokenValue("token").header("alg", "RS256").subject(id.toString()).build();
    }

    @AfterEach
    void clean() {
        db.update("delete from portfolios where owner_id = ?", owner);
        db.update("delete from users where id = ?", owner);
        if (stock != null) {
            db.update("delete from instrument_quotes where listing_id in (select id from instrument_listings where instrument_id = ?)", stock);
            db.update("delete from instrument_listings where instrument_id = ?", stock);
            db.update("delete from instruments where id = ?", stock);
        }
    }

    private void createStock() {
        stock = db.queryForObject("""
            insert into instruments(ticker, name, type, currency, active, created_date, last_modified_date)
            values ('TEST', 'Test', 1, 'RUB', true, now(), now()) returning id
            """, Long.class);
    }

    @Test
    void preservesTradeRateAcrossTariffChangesAndSupportsManualOverrides() throws Exception {
        createStock();
        var account = send(post(path + "/accounts"), """
            {"name":"Брокер","commissionRate":0.3}
            """, 201).get("id").asString();
        var deposit = operation(account, "DEPOSIT", "\"amount\":10000", 201);
        assertCommission(deposit, "0", null);
        var trade = "\"instrumentId\":" + stock + ",\"quantity\":10,\"price\":1000";
        var rejected = operation(account, "BUY", trade, 422);
        assertEquals(10030, rejected.get("required").asInt());
        operation(account, "DEPOSIT", "\"amount\":20000", 201);
        var buy = operation(account, "BUY", trade, 201);
        assertCommission(buy, "30", "0.3");
        assertEquals(19970, cash(account));

        var url = path + "/transactions/" + buy.get("id").asString();
        send(patch(path + "/accounts/" + account), "{\"commissionRate\":0.5}", 200);
        assertCommission(send(get(url), "", 200), "30", "0.3");
        assertCommission(send(patch(url), "{\"quantity\":20}", 200), "60", "0.3");
        assertEquals(9940, cash(account));
        assertCommission(send(patch(url), "{\"commission\":15}", 200), "15", null);
        assertCommission(send(patch(url), "{\"price\":500}", 200), "15", null);
        assertCommission(send(patch(url), "{\"commission\":null}", 200), "50", "0.5");
        assertCommission(operation(account, "SELL", trade + ",\"commission\":null", 201), "50", "0.5");
        assertCommission(operation(account, "SELL", trade + ",\"commission\":0", 201), "0", null);
        assertEquals(39900, cash(account));
    }

    @Test
    void keepsZeroWithoutTariffAndRoundsAutomaticFeeToLedgerPrecision() throws Exception {
        createStock();
        operation(first, "DEPOSIT", "\"amount\":10", 201);
        var trade = "\"instrumentId\":" + stock + ",\"quantity\":1,\"price\":0.000001";
        var buy = operation(first, "BUY", trade, 201);
        assertCommission(buy, "0", null);
        send(patch(path + "/accounts/" + first), "{\"commissionRate\":0.5}", 200);
        var url = path + "/transactions/" + buy.get("id").asString();
        assertCommission(send(patch(url), "{\"quantity\":2}", 200), "0", null);
        assertCommission(operation(first, "BUY", trade, 201), "0.00000001", "0.5");
    }

    private void assertCommission(JsonNode operation, String amount, String rate) {
        assertEquals(amount, operation.get("commission").decimalValue().stripTrailingZeros().toPlainString());
        var applied = operation.get("appliedCommissionRate");
        if (rate == null) {
            assertTrue(applied.isNull());
        } else {
            assertEquals(rate, applied.decimalValue().stripTrailingZeros().toPlainString());
        }
    }

    @Test
    void keepsCashSharesAndFeesSeparateAndRollsBackInvalidHistory() throws Exception {
        createStock();
        assertTrue(send(get("/instruments?query=TEST"), "", 200).size() > 0);
        assertEquals(stock.longValue(), send(get("/instruments/" + stock), "", 200).get("id").asLong());
        var second = send(post(path + "/accounts"), """
            {"name":"Второй","commissionRate":0.3}
            """, 201).get("id").asString();
        var deposit = operation(first, "DEPOSIT", "\"amount\":1000", 201);
        operation(second, "DEPOSIT", "\"amount\":100", 201);
        var trade = "\"instrumentId\":" + stock + ",\"quantity\":2,\"price\":50,\"commission\":1";
        assertEquals("INSUFFICIENT_FUNDS", operation(second, "BUY", trade, 422).get("code").asString());
        operation(first, "BUY", trade, 201);
        assertEquals("INSUFFICIENT_POSITION", operation(second, "SELL", trade, 422).get("code").asString());
        var url = path + "/transactions/" + deposit.get("id").asString();
        send(patch(url), "{\"amount\":100}", 422);
        send(delete(url), "", 422);
        send(post(path + "/transactions"), """
            {"accountId":"%s","type":"WITHDRAWAL","currency":"RUB","amount":1,"transactionDate":"2024-01-01T00:00:00Z"}
            """.formatted(first), 422);
        assertEquals(899, cash(first));
        assertEquals(100, cash(second));
        assertEquals(3, send(get(path + "/transactions"), "", 200).size());
        var summary = send(get(path + "/summary"), "", 200);
        assertEquals(999, summary.get("cashValue").asInt());
        assertTrue(summary.get("totalValue").isNull());
        assertEquals(stock.longValue(), summary.get("missingQuotes").get(0).asLong());
        send(patch(url), "{\"amount\":1100}", 200);
        assertEquals(999, cash(first));
        var sale = operation(first, "SELL", trade, 201);
        assertEquals(1098, cash(first));
        assertEquals(0, send(get(path + "/positions"), "", 200).size());
        send(delete(path + "/transactions/" + sale.get("id").asString()), "", 204);
        var position = send(get(path + "/positions"), "", 200).get(0);
        assertEquals(101, position.get("costBasis").asInt());
        assertEquals("TEST", position.get("ticker").asString());
        assertEquals("Test", position.get("name").asString());
        assertEquals("STOCK", position.get("type").asString());
        assertTrue(position.get("isin").isNull());
        db.update("update instruments set isin = 'XX0000000001' where id = ?", stock);
        var filtered = send(get(path + "/positions?accountId=" + first), "", 200).get(0);
        assertEquals("XX0000000001", filtered.get("isin").asString());
        send(delete(path + "/accounts/" + first), "", 409);
        send(delete(path), "", 204);
        send(get(path), "", 404);
    }

    @Test
    void checksOwnerScopeCurrencyAndArchive() throws Exception {
        mvc.perform(get(path + "/accounts").header("Authorization", "Bearer other")).andExpect(status().isNotFound());
        send(get(path + "/cash?accountId=" + UUID.randomUUID()), "", 404);
        send(patch(path), "{\"mainCurrency\":\"BAD\"}", 400);
        send(patch(path), "{\"name\":null}", 400);
        send(patch(path), "{\"mainCurrency\":\"USD\"}", 200);
        send(patch(path + "/accounts/" + first), "{\"commissionRate\":-1}", 400);
        operation(first, "DEPOSIT", "\"amount\":100", 201);
        send(post(path + "/transactions"), """
            {"accountId":"%s","type":"WITHDRAWAL","currency":"USD","amount":1,"transactionDate":"2025-01-02T00:00:00Z"}
            """.formatted(first), 422);
        send(patch(path + "/accounts/" + first), "{\"archived\":true}", 200);
        operation(first, "DEPOSIT", "\"amount\":1", 409);
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void valuesCashInSelectedCurrencyWithoutChangingAccountBalance() throws Exception {
        send(patch(path), "{\"mainCurrency\":\"USD\"}", 200);
        operation(first, "DEPOSIT", "\"amount\":100", 201);
        db.update("""
            insert into currency_rate_history(base_currency, quote_currency, rate, rate_date, source,
                                              created_date, last_modified_date)
            values ('USD', 'RUB', 80, (now() at time zone 'Europe/Moscow')::date, ?, now(), now())
            """, "!" + owner.toString().substring(0, 20));
        var summary = send(get(path + "/summary"), "", 200);
        assertEquals("USD", summary.get("currency").asString());
        assertEquals("1.25", summary.get("totalValue").decimalValue().stripTrailingZeros().toPlainString());
        assertEquals(100, cash(first));
    }

    @Test
    void managesIndependentCategoryTreesWithoutChangingHoldings() throws Exception {
        createStock();
        var categories = path + "/categories";
        var firstCategory = send(post(categories), """
            {"name":" По отраслям ","description":"Первая"}
            """, 201);
        var url = categories + "/" + firstCategory.get("id").asString();
        var other = categories + "/" + send(post(categories), """
            {"name":"По валютам"}
            """, 201).get("id").asString();
        assertEquals(2, send(get(categories), "", 200).size());
        assertEquals("По отраслям", send(get(url), "", 200).get("name").asString());
        send(patch(url), """
            {"name":"Отрасли","description":null}
            """, 200);
        assertTrue(send(get(url), "", 200).get("description").isNull());
        assertEquals(0, send(get(url + "/positions"), "", 200).get("positions").size());

        var root = UUID.randomUUID();
        var leaf = UUID.randomUUID();
        var tree = """
            {"positions":[
              {"id":"%s","parentId":"%s","name":"Банки","targetShare":1,"tolerance":0.015,
               "instruments":[{"instrumentId":%d}]},
              {"id":"%s","name":"Акции","targetShare":1,"tolerance":0.05,"instruments":[]}
            ]}
            """.formatted(leaf, root, stock, root);
        send(put(url + "/positions"), tree, 200);
        send(put(other + "/positions"), tree, 200);
        var saved = send(get(url + "/positions"), "", 200).get("positions").get(0);
        assertEquals(root.toString(), saved.get("parentId").asString());
        assertEquals("0.015", saved.get("tolerance").decimalValue().stripTrailingZeros().toPlainString());
        assertTrue(saved.get("instruments").get(0).get("targetShare").isNull());

        var moved = """
            {"positions":[
              {"id":"%s","name":"Акции","targetShare":0.6,"tolerance":0.01,
               "instruments":[{"instrumentId":%d,"targetShare":1}]},
              {"id":"%s","name":"Фонды","targetShare":0.4,"tolerance":0,"instruments":[]}
            ]}
            """.formatted(root, stock, leaf);
        send(put(url + "/positions"), moved, 200);
        var updated = send(get(url + "/positions"), "", 200).get("positions");
        assertEquals(root.toString(), updated.get(0).get("id").asString());
        assertEquals(1, updated.get(0).get("instruments").get(0).get("targetShare").asInt());
        assertTrue(updated.get(1).get("parentId").isNull());
        assertEquals(saved, send(get(other + "/positions"), "", 200).get("positions").get(0));
        assertEquals(0, send(get(path + "/positions"), "", 200).size());

        send(put(url + "/positions"), "{\"positions\":[]}", 200);
        assertEquals(0, send(get(url + "/positions"), "", 200).get("positions").size());
        send(delete(other), "", 204);
        send(get(other + "/positions"), "", 404);
        assertEquals(1, send(get(categories), "", 200).size());
        send(put(url + "/positions"), tree, 200);
        send(delete(path), "", 204);
        assertEquals(0, db.queryForObject("select count(*) from category_instruments where instrument_id = ?",
            Integer.class, stock));
    }

    @Test
    void rejectsInvalidCategoryEditsWithoutLosingExistingTree() throws Exception {
        createStock();
        var categories = path + "/categories";
        send(post(categories), "{\"name\":\" \"}", 400);
        var url = categories + "/" + send(post(categories), "{\"name\":\"Цели\"}", 201).get("id").asString();
        send(patch(url), "{\"name\":null}", 400);
        var positions = url + "/positions";
        var id = UUID.randomUUID();
        var tree = """
            {"positions":[{"id":"%s","name":"Банки","targetShare":1,"tolerance":0.02,
             "instruments":[{"instrumentId":%d}]}]}
            """.formatted(id, stock);
        send(put(positions), tree, 200);
        var before = send(get(positions), "", 200);
        send(put(positions), tree.replace("0.02", "-1"), 400);
        send(put(positions), tree.replace("0.02", "0.123456789"), 400);
        send(put(positions), tree.replace("Share\":1", "Share\":0.5"), 400);
        send(put(positions), tree.replace("Банки", " "), 400);
        send(put(positions), tree.replace("\"id\":", "\"parentId\":\"" + id + "\",\"id\":"), 400);
        send(put(positions), tree.replace("Id\":" + stock, "Id\":" + Long.MAX_VALUE), 400);
        send(put(positions), tree.replace("\"instrumentId\":", "\"targetShare\":0.3,\"instrumentId\":"), 400);
        send(put(positions), tree.replace("[{\"instrumentId", "[{\"instrumentId\":" + stock + "},{\"instrumentId"), 400);
        assertEquals(before, send(get(positions), "", 200));
    }

    @Test
    void scopesCategoriesAndPositionsToBothOwnerAndPortfolio() throws Exception {
        var categories = path + "/categories";
        var id = send(post(categories), "{\"name\":\"Цели\"}", 201).get("id").asString();
        var url = categories + "/" + id;
        var second = send(post("/portfolios"), "{\"name\":\"Другой\"}", 201).get("id").asString();
        var wrong = "/portfolios/" + second + "/categories/" + id;
        send(get(wrong), "", 404);
        send(put(wrong + "/positions"), "{\"positions\":[]}", 404);
        send(delete(wrong), "", 404);

        for (var request : java.util.List.of(get(categories), post(categories).content("{\"name\":\"Тест\"}"),
            get(url), patch(url).content("{\"name\":\"Тест\"}"), delete(url), get(url + "/positions"),
            put(url + "/positions").content("{\"positions\":[]}"))) {
            mvc.perform(request.header("Authorization", "Bearer other").contentType("application/json"))
                .andExpect(status().isNotFound());
        }
        assertEquals("Цели", send(get(url), "", 200).get("name").asString());
    }

    private String category(String positions) throws Exception {
        var id = send(post(path + "/categories"), "{\"name\":\"Стратегия\"}", 201).get("id").asString();
        send(put(path + "/categories/" + id + "/positions"), "{\"positions\":[" + positions + "]}", 200);
        return id;
    }

    private String stockCategory() throws Exception {
        return category("""
            {"id":"%s","name":"Акции","targetShare":1,"tolerance":0,"instruments":[{"instrumentId":%d}]}
            """.formatted(UUID.randomUUID(), stock));
    }

    private long createListing() {
        return db.queryForObject("""
            insert into instrument_listings(instrument_id, exchange, sec_id, engine, market, board_id,
                trading_currency, lot_size, is_primary, active, created_date, last_modified_date)
            values (?, 'MOEX', ?, 'stock', 'shares', 'TQBR', 'RUB', 2, true, true, now(), now()) returning id
            """, Long.class, stock, "T" + stock);
    }

    private void quoteStock() {
        var listing = createListing();
        db.update("""
            insert into instrument_quotes(listing_id, last_price, quote_time, created_date, last_modified_date)
            values (?, 10, now(), now(), now())
            """, listing);
    }

    @Test
    void firstHoldingLoadsQuoteBeforeSummaryAndReusesItForStrategy() throws Exception {
        createStock();
        createListing();
        var ticker = "T" + stock;
        when(moex.quotes("shares", ticker)).thenReturn(new MoexQuotes(
            new MoexClient.Table(List.of("SECID", "BOARDID"), List.of(List.of(ticker, "TQBR"))),
            new MoexClient.Table(List.of("SECID", "BOARDID", "LAST", "SYSTIME"),
                List.of(List.of(ticker, "TQBR", "12", "2026-12-23 13:15:00")))));
        operation(first, "OPENING_BALANCE", "\"instrumentId\":" + stock + ",\"quantity\":2,\"price\":10", 201);
        assertEquals(24, send(get(path + "/summary"), "", 200).get("assetsValue").asInt());
        stockCategory();
        verify(moex).quotes("shares", ticker);
    }

    @Test
    void unavailableExchangeDoesNotPreventAddingTargetsOrAssets() throws Exception {
        createStock();
        createListing();
        var ticker = "T" + stock;
        when(moex.quotes("shares", ticker)).thenThrow(new IllegalStateException("MOEX unavailable"));
        stockCategory();
        verify(moex).quotes("shares", ticker);
        operation(first, "TRANSFER_IN", "\"instrumentId\":" + stock + ",\"quantity\":2,\"price\":10", 201);
        assertEquals(2, send(get(path + "/positions"), "", 200).get(0).get("quantity").asInt());
        assertEquals(stock.longValue(), send(get(path + "/summary"), "", 200).get("missingQuotes").get(0).asLong());
    }

    @Test
    void calculatesLocalSharesAndChecksStrictToleranceAcrossAccounts() throws Exception {
        createStock();
        quoteStock();
        var second = send(post(path + "/accounts"), "{\"name\":\"ИИС\"}", 201).get("id").asString();
        operation(first, "DEPOSIT", "\"amount\":70", 201);
        operation(second, "DEPOSIT", "\"amount\":30", 201);
        var trade = "\"instrumentId\":" + stock + ",\"quantity\":3,\"price\":10";
        operation(first, "BUY", trade, 201);
        operation(second, "BUY", trade, 201);
        send(patch(path + "/accounts/" + second), "{\"archived\":true}", 200);
        var root = UUID.randomUUID();
        var category = category("""
            {"id":"%s","parentId":"%s","name":"Банки","targetShare":0.8,"tolerance":0.1,
             "instruments":[{"instrumentId":%d,"targetShare":1}]},
            {"id":"%s","parentId":"%s","name":"ИТ","targetShare":0.2,"tolerance":0.2,"instruments":[]},
            {"id":"%s","name":"Акции","targetShare":1,"tolerance":0.4,"instruments":[]}
            """.formatted(UUID.randomUUID(), root, stock, UUID.randomUUID(), root, root));
        var result = send(get(path + "/categories/" + category + "/analysis"), "", 200);
        assertEquals(100, result.get("portfolioValueRub").asInt());
        assertEquals(40, result.get("cashValueRub").asInt());
        var positions = result.get("positions");
        assertEquals(60, positions.get(2).get("valueRub").asInt());
        assertEquals("-0.4", positions.get(2).get("deviation").decimalValue().stripTrailingZeros().toPlainString());
        assertEquals(false, positions.get(2).get("outsideTolerance").asBoolean());
        assertEquals(1, positions.get(0).get("actualShare").asInt());
        assertEquals("0.2", positions.get(0).get("deviation").decimalValue().stripTrailingZeros().toPlainString());
        assertTrue(positions.get(0).get("outsideTolerance").asBoolean());
        assertEquals(0, positions.get(0).get("instruments").get(0).get("deviation").asInt());
        assertEquals(false, positions.get(1).get("outsideTolerance").asBoolean());
        send(post(path + "/rebalancing"), """
            {"selectedCategoryId":"%s","accountId":"%s"}
            """.formatted(category, second), 422);
    }

    @Test
    void recommendsWholeLotsWithVirtualFundsAndPreviewsOtherCategoriesWithoutWriting() throws Exception {
        createStock();
        quoteStock();
        var category = stockCategory();
        var other = stockCategory();
        var empty = category("");
        operation(first, "DEPOSIT", "\"amount\":25", 201);
        var second = send(post(path + "/accounts"), "{\"name\":\"Второй\"}", 201).get("id").asString();
        var request = """
            {"selectedCategoryId":"%s","accountId":"%s","additionalFunds":45,"currency":"RUB","mode":"EXACT"}
            """.formatted(category, second);
        var response = send(post(path + "/rebalancing"), request, 200);
        assertEquals("EXACT", response.get("mode").asString());
        assertEquals(empty, response.get("emptyCategoryIds").get(0).asString());
        assertEquals(1, response.get("trades").size());
        var trade = response.get("trades").get(0);
        assertEquals(second, trade.get("accountId").asString());
        assertEquals("BUY", trade.get("direction").asString());
        assertEquals(2, trade.get("lots").asInt());
        assertEquals(40, trade.get("amount").asInt());
        var impacts = response.get("categoryImpacts");
        assertEquals(impacts.get(category), impacts.get(other));
        assertEquals("0.428571428571", impacts.get(category).get("deviationAfter").decimalValue().toPlainString());
        assertEquals(25, cash(first));
        assertEquals(0, send(get(path + "/cash?accountId=" + second), "", 200).size());
        assertEquals(1, send(get(path + "/transactions"), "", 200).size());
        assertEquals(0, send(get(path + "/positions"), "", 200).size());
        var automatic = send(post(path + "/rebalancing"), "{\"selectedCategoryId\":\"" + category + "\"}", 200);
        assertEquals("ANNEALING", automatic.get("mode").asString());
        assertEquals(1, automatic.get("trades").get(0).get("lots").asInt());
        send(post(path + "/rebalancing"), request.replace(":45,", ":10000000,"), 422);
    }

    @Test
    void sellsOnlyWhenExplicitlyAllowedAndLeavesOddUnitsOnAccount() throws Exception {
        createStock();
        quoteStock();
        operation(first, "DEPOSIT", "\"amount\":30", 201);
        operation(first, "BUY", "\"instrumentId\":" + stock + ",\"quantity\":3,\"price\":10", 201);
        var category = category("""
            {"id":"%s","name":"Акции","targetShare":0,"tolerance":0,"instruments":[{"instrumentId":%d}]},
            {"id":"%s","name":"Фонды","targetShare":1,"tolerance":0,"instruments":[]}
            """.formatted(UUID.randomUUID(), stock, UUID.randomUUID()));
        var endpoint = path + "/rebalancing";
        var body = "{\"selectedCategoryId\":\"" + category + "\",\"mode\":\"EXACT\"}";
        assertEquals(0, send(post(endpoint), body, 200).get("trades").size());
        var result = send(post(endpoint), body.replace("}", ",\"allowSelling\":true}"), 200);
        assertEquals("SELL", result.get("trades").get(0).get("direction").asString());
        assertEquals(1, result.get("trades").get(0).get("lots").asInt());
        assertEquals(20, result.get("remainingCash").get(0).get("balance").asInt());
        assertEquals(3, send(get(path + "/positions"), "", 200).get(0).get("quantity").asInt());
    }

    @Test
    void checksStrategyOwnershipFundingMissingPricesAndEmptyPortfolio() throws Exception {
        createStock();
        var category = stockCategory();
        var url = path + "/categories/" + category + "/analysis";
        var rec = path + "/rebalancing";
        var body = "{\"selectedCategoryId\":\"" + category + "\"}";
        var empty = send(get(url), "", 200).get("positions").get(0);
        assertTrue(empty.get("actualShare").isNull());
        assertTrue(empty.get("outsideTolerance").isNull());
        mvc.perform(get(url).header("Authorization", "Bearer other")).andExpect(status().isNotFound());
        mvc.perform(post(rec).header("Authorization", "Bearer other").contentType("application/json").content(body))
            .andExpect(status().isNotFound());
        send(post(rec), body.replace(category, UUID.randomUUID().toString()), 404);
        send(post(rec), body.replace("}", ",\"additionalFunds\":10}"), 400);
        send(post(rec), body.replace("}", ",\"accountId\":\"" + UUID.randomUUID() + "\"}"), 404);
        operation(first, "DEPOSIT", "\"amount\":50", 201);
        operation(first, "BUY", "\"instrumentId\":" + stock + ",\"quantity\":2,\"price\":10", 201);
        send(get(url), "", 422);
        send(post(rec), body, 422);
        quoteStock();
        var other = category("""
            {"id":"%s","name":"Без назначения","targetShare":1,"tolerance":0,"instruments":[]}
            """.formatted(UUID.randomUUID()));
        var analysis = send(get(path + "/categories/" + other + "/analysis"), "", 200);
        assertEquals(stock.longValue(), analysis.get("unassignedInstrumentIds").get(0).asLong());
        send(post(rec), body.replace(category, other), 422);
        send(post(rec), body.replace("}", ",\"mode\":\"UNKNOWN\"}"), 400);
    }

    private int cash(String account) throws Exception {
        return send(get(path + "/cash?accountId=" + account), "", 200).get(0).get("balance").asInt();
    }

    private JsonNode operation(String account, String type, String fields, int status) throws Exception {
        return send(post(path + "/transactions"), """
            {"accountId":"%s","type":"%s","currency":"RUB","transactionDate":"2025-01-01T00:00:00Z",%s}
            """.formatted(account, type, fields), status);
    }

    private JsonNode send(MockHttpServletRequestBuilder request, String body, int expected) throws Exception {
        var result = mvc.perform(request.header("Authorization", "Bearer owner").contentType("application/json")
            .content(body)).andExpect(status().is(expected)).andReturn().getResponse();
        return expected == 204 ? null : mapper.readTree(result.getContentAsByteArray());
    }
}
