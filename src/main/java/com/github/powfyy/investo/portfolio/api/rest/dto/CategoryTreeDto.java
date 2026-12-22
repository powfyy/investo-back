package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Полное дерево в произвольном порядке. Пустой список удаляет все позиции категории. */
public record CategoryTreeDto(@NotNull List<@NotNull @Valid CategoryPositionDto> positions) {
}
