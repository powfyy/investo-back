package com.github.powfyy.investo.portfolio.internal.integration;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Клиент информационно-статистического сервера Московской биржи (MOEX ISS).
 */
@FeignClient(name = "moex", url = "${market-data.moex-url:https://iss.moex.com/iss}")
public interface MoexClient {

    /**
     * Загружает параметры торгов для всех режимов указанного рынка.
     *
     * @param market код рынка, например {@code shares} или {@code bonds}
     * @return строки с тикером, режимом торгов, размером лота и валютой
     */
    @GetMapping("/engines/stock/markets/{market}/securities.json?iss.meta=off&iss.only=securities")
    Securities listings(@PathVariable("market") String market);

    /**
     * Загружает страницу справочника торгуемых инструментов.
     *
     * @param market код рынка фондовой секции
     * @param start смещение первой строки от начала выборки, начиная с нуля
     * @return до 100 записей с данными эмитента и основным режимом торгов
     */
    @GetMapping("/securities.json?iss.meta=off&is_trading=1&engine=stock&limit=100")
    Securities directory(@RequestParam("market") String market, @RequestParam("start") int start);

    /** Параметры бумаг и последние сделки по режимам торгов выбранных тикеров. */
    @GetMapping("/engines/stock/markets/{market}/securities.json?iss.meta=off")
    MoexQuotes quotes(@PathVariable("market") String market, @RequestParam("securities") String tickers);

    /**
     * Запрашивает средневзвешенные курсы валютного рынка.
     *
     * @return таблица {@code wap_rates} с ценами, номиналами и датами торгов
     */
    @GetMapping("/statistics/engines/currency/markets/selt/rates.json?iss.meta=off&iss.only=wap_rates")
    Rates rates();

    /**
     * Ответ ISS с таблицей инструментов.
     *
     * @param securities строки справочника или параметры торгов
     */
    record Securities(Table securities) {}

    /**
     * Ответ ISS с курсами валют.
     *
     * @param wap_rates средневзвешенные курсы по инструментам валютного рынка
     */
    record Rates(Table wap_rates) {}

    /**
     * Таблица ISS с отдельным списком имён столбцов.
     *
     * @param columns имена столбцов в порядке следования значений
     * @param data строки таблицы, включая пропущенные значения {@code null}
     */
    record Table(List<String> columns, List<List<String>> data) {
        /**
         * Сопоставляет значения с именами столбцов из ответа ISS.
         *
         * @return строки с исходным регистром имён столбцов
         */
        public List<Map<String, String>> rows() {
            return data.stream().map(values -> {
                Map<String, String> row = new HashMap<>();
                for (int i = 0; i < columns.size(); i++) {
                    row.put(columns.get(i), values.get(i));
                }
                return row;
            }).toList();
        }
    }
}
