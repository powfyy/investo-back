package com.github.powfyy.investo.portfolio.api.rest.dto;

import java.util.UUID;

/** Параметры категории. Дерево загружается отдельно через ресурс positions. */
public record CategoryDto(UUID id, String name, String description) {
}
