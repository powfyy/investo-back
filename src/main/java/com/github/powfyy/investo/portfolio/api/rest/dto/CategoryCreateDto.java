package com.github.powfyy.investo.portfolio.api.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Новая категория создаётся с пустым деревом.
 */
public record CategoryCreateDto(@NotBlank @Size(max = 255) String name, String description) {
}
