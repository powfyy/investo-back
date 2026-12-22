package com.github.powfyy.investo.rebalancing.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/**
 * Деньги разных счетов и валют не взаимозаменяемы.
 */
public record BudgetDto(@NotNull UUID accountId, @NotNull @Pattern(regexp = "[A-Z]{3}") String currency) {
}
