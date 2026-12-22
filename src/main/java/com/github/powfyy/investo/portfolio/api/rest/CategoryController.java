package com.github.powfyy.investo.portfolio.api.rest;

import com.github.powfyy.investo.portfolio.api.rest.dto.*;
import com.github.powfyy.investo.portfolio.internal.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Категории анализа и позиции стратегии текущего пользователя.
 */
@RestController
@RequestMapping("/portfolios/{portfolioId}/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categories;

    @GetMapping
    public List<CategoryDto> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId) {
        return categories.list(UUID.fromString(jwt.getSubject()), portfolioId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId,
                              @Valid @RequestBody CategoryCreateDto request) {
        return categories.create(UUID.fromString(jwt.getSubject()), portfolioId, request);
    }

    @GetMapping("/{categoryId}")
    public CategoryDto get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId,
                           @PathVariable UUID categoryId) {
        return categories.get(UUID.fromString(jwt.getSubject()), portfolioId, categoryId);
    }

    @PatchMapping("/{categoryId}")
    public CategoryDto patch(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId,
                             @PathVariable UUID categoryId, @Valid @RequestBody CategoryPatchDto request) {
        return categories.patch(UUID.fromString(jwt.getSubject()), portfolioId, categoryId, request);
    }

    @DeleteMapping("/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId,
                       @PathVariable UUID categoryId) {
        categories.delete(UUID.fromString(jwt.getSubject()), portfolioId, categoryId);
    }

    /**
     * Возвращает дерево стратегии. Фактические остатки доступны по адресу /portfolios/{id}/positions.
     */
    @GetMapping("/{categoryId}/positions")
    public CategoryTreeDto positions(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId,
                                     @PathVariable UUID categoryId) {
        return categories.positions(UUID.fromString(jwt.getSubject()), portfolioId, categoryId);
    }

    /**
     * Заменяет дерево целиком. Передайте все сохраняемые позиции, включая неизменённые.
     */
    @PutMapping("/{categoryId}/positions")
    public CategoryTreeDto replace(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID portfolioId,
                                   @PathVariable UUID categoryId, @Valid @RequestBody CategoryTreeDto request) {
        return categories.replace(UUID.fromString(jwt.getSubject()), portfolioId, categoryId, request);
    }
}
