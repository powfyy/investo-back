package com.github.powfyy.investo.portfolio.internal.integration;

/** Таблицы ISS связаны по SECID и BOARDID, порядок строк может отличаться. */
public record MoexQuotes(MoexClient.Table securities, MoexClient.Table marketdata) {}
