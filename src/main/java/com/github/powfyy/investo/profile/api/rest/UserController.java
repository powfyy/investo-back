package com.github.powfyy.investo.profile.api.rest;

import com.github.powfyy.investo.profile.api.rest.dto.UserPatchDto;
import com.github.powfyy.investo.profile.internal.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Currency;
import java.util.UUID;

@RestController
@RequestMapping("/users/me")
public class UserController {

    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    public Profile me(@AuthenticationPrincipal Jwt jwt) {
        return users.profile(UUID.fromString(jwt.getSubject()));
    }

    @PatchMapping
    public Profile patch(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UserPatchDto request) {
        try {
            request.getDefaultCurrency().ifPresent(Currency::getInstance);
            request.getTimezone().ifPresent(ZoneId::of);
        } catch (IllegalArgumentException | DateTimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректная валюта или часовой пояс");
        }
        return users.patch(UUID.fromString(jwt.getSubject()), request);
    }

    public record Profile(UUID id, String email, String firstName, String lastName, String defaultCurrency, String timezone) {
    }
}
