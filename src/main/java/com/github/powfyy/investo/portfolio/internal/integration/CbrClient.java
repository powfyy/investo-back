package com.github.powfyy.investo.portfolio.internal.integration;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Клиент Банка России для получения официальных курсов валют.
 */
@FeignClient(name = "cbr", url = "${market-data.cbr-url:https://www.cbr.ru}")
public interface CbrClient {

    /**
     * Запрашивает курсы на последнюю опубликованную дату.
     *
     * @return XML в исходной кодировке Банка России
     */
    @GetMapping("/scripts/XML_daily.asp")
    byte[] daily();
}
