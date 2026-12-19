package com.github.powfyy.investo.auth.api.rest;

import com.github.powfyy.investo.auth.api.rest.dto.ChangePasswordDto;
import com.github.powfyy.investo.auth.api.rest.dto.CredentialsDto;
import com.github.powfyy.investo.auth.api.rest.dto.RefreshDto;
import com.github.powfyy.investo.auth.api.rest.dto.TokensDto;
import com.github.powfyy.investo.auth.internal.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Обрабатывает запросы аутентификации и передаёт сервису адреса в нижнем регистре.
 */
@RestController
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    /**
     * Регистрирует пользователя и возвращает первую пару токенов с кодом 201.
     */
    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokensDto register(@Valid @RequestBody CredentialsDto request) {
        return auth.register(request.normalizedEmail(), request.password());
    }

    /**
     * Выдаёт пару токенов по адресу электронной почты и паролю.
     */
    @PostMapping("/auth/login")
    public TokensDto login(@Valid @RequestBody CredentialsDto request) {
        return auth.login(request.normalizedEmail(), request.password());
    }

    /**
     * Обменивает одноразовый токен обновления на новую пару токенов.
     */
    @PostMapping("/auth/refresh")
    public TokensDto refresh(@Valid @RequestBody RefreshDto request) {
        return auth.refresh(request.refreshToken());
    }

    @PutMapping("/users/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordDto request) {
        auth.changePassword(UUID.fromString(jwt.getSubject()), request.currentPassword(), request.newPassword());
    }

    /**
     * Отзывает токен обновления и возвращает код 204 без тела ответа.
     */
    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshDto request) {
        auth.logout(request.refreshToken());
    }
}
