package com.github.powfyy.investo.rebalancing.internal.dto;

import com.github.powfyy.investo.rebalancing.api.dto.AssetDto;

import java.math.BigDecimal;

/** Цена лота в валюте бюджета и в рублях, число доступных лотов и индекс цели. */
public record OptionDto(AssetDto asset, BigDecimal cost, BigDecimal rub, BigDecimal sellable, int group) {
}
