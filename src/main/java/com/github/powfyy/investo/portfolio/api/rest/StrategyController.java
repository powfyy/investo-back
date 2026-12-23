package com.github.powfyy.investo.portfolio.api.rest;

import com.github.powfyy.investo.portfolio.api.rest.dto.CategoryAnalysisDto;
import com.github.powfyy.investo.portfolio.api.rest.dto.RecommendationDto;
import com.github.powfyy.investo.portfolio.api.rest.dto.RecommendationRequestDto;
import com.github.powfyy.investo.portfolio.internal.service.StrategyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Анализ стратегии и расчёт рекомендаций без записи операций в журнал.
 */
@RestController
@RequestMapping("/portfolios/{portfolioId}")
@RequiredArgsConstructor
public class StrategyController {

    private final StrategyService strategy;

    /**
     * Стоимость в рублях и отклонения фактических долей относительно родительских позиций.
     */
    @GetMapping("/categories/{categoryId}/analysis")
    public CategoryAnalysisDto analyze(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId,
                                       @PathVariable UUID categoryId) {
        return strategy.analyze(UUID.fromString(jwt.getSubject()), portfolioId, categoryId);
    }

    /**
     * Подбирает сделки по выбранной категории и оценивает их влияние на другие категории.
     */
    @PostMapping("/rebalancing")
    public RecommendationDto recommend(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId,
                                       @RequestBody @Valid RecommendationRequestDto request) {
        return strategy.recommend(UUID.fromString(jwt.getSubject()), portfolioId, request);
    }
}
