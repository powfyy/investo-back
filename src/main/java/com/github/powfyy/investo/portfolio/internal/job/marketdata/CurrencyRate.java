package com.github.powfyy.investo.portfolio.internal.job.marketdata;

import com.github.powfyy.investo.portfolio.internal.integration.MoexClient;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Курс одной единицы иностранной валюты в рублях.
 *
 * @param currency трёхбуквенный код валюты
 * @param date дата курса по данным источника
 * @param value положительная стоимость одной единицы валюты в рублях
 */
public record CurrencyRate(String currency, LocalDate date, BigDecimal value) {

    private static final Set<String> CODES = Currency.getAvailableCurrencies().stream()
        .map(Currency::getCurrencyCode).collect(Collectors.toSet());

    public CurrencyRate {
        if (!currency.matches("[A-Z]{3}") || value.signum() <= 0) {
            throw new IllegalArgumentException("Invalid rate for " + currency);
        }
    }

    /**
     * Выбирает валютные пары с расчётами завтра ({@code RUB_TOM}) и учитывает номинал.
     *
     * @param table таблица {@code wap_rates} из ISS
     * @return курсы распознанных валют, для которых биржа передала цену
     */
    public static List<CurrencyRate> fromMoex(MoexClient.Table table) {
        List<CurrencyRate> rates = new ArrayList<>();
        for (var row : table.rows()) {
            String pair = row.get("shortname");
            if (pair.matches("[A-Z]{3}RUB_TOM") && CODES.contains(pair.substring(0, 3))
                && row.get("price") != null) {
                rates.add(new CurrencyRate(pair.substring(0, 3), LocalDate.parse(row.get("tradedate")),
                    perUnit(row.get("price"), row.get("nominal"))));
            }
        }
        return rates;
    }

    /**
     * Читает дату действия курсов из {@code ValCurs} и делит стоимость на номинал валюты.
     *
     * @param xml документ {@code XML_daily.asp} в исходной кодировке
     * @return официальные курсы за единицу валюты
     * @throws Exception если не удалось настроить XML-парсер или прочитать документ
     */
    public static List<CurrencyRate> fromCbr(byte[] xml) throws Exception {
        var factory = DocumentBuilderFactory.newDefaultInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        var root = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml)).getDocumentElement();
        var date = LocalDate.parse(root.getAttribute("Date"), DateTimeFormatter.ofPattern("dd.MM.uuuu"));
        var currencies = root.getElementsByTagName("Valute");
        List<CurrencyRate> rates = new ArrayList<>();
        for (int i = 0; i < currencies.getLength(); i++) {
            var entry = (Element) currencies.item(i);
            String code = entry.getElementsByTagName("CharCode").item(0).getTextContent();
            String value = entry.getElementsByTagName("Value").item(0).getTextContent();
            String nominal = entry.getElementsByTagName("Nominal").item(0).getTextContent();
            rates.add(new CurrencyRate(code, date, perUnit(value.replace(',', '.'), nominal)));
        }
        return rates;
    }

    private static BigDecimal perUnit(String price, String nominal) {
        return new BigDecimal(price).divide(new BigDecimal(nominal), 10, RoundingMode.HALF_UP);
    }
}
