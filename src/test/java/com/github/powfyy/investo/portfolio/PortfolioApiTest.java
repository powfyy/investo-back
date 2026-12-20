package com.github.powfyy.investo.portfolio;

import com.github.powfyy.investo.IntegrationTest;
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

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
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
        assertEquals(101, send(get(path + "/positions"), "", 200).get(0).get("costBasis").asInt());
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
