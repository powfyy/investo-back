package com.github.powfyy.investo.profile.internal.entity;

import com.github.powfyy.investo.common.api.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

/**
 * Таблица {@code users}. Учётные записи пользователей.
 */
@Getter
@Setter
@Entity
@DynamicUpdate
@Table(name = "users",
    uniqueConstraints = @UniqueConstraint(columnNames = {"email"}))
public class UserEntity extends AuditedEntity {

    protected UserEntity() {
    }

    /**
     * Идентификатор пользователя ({@code id}).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Уникальный адрес электронной почты ({@code email}).
     */
    @Column(name = "email", nullable = false, length = 255)
    private String email;

    /**
     * Хеш пароля пользователя ({@code password_hash}).
     */
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    /**
     * Имя пользователя ({@code first_name}).
     */
    @Column(name = "first_name", length = 100)
    private String firstName;

    /**
     * Фамилия пользователя ({@code last_name}).
     */
    @Column(name = "last_name", length = 100)
    private String lastName;

    /**
     * Код валюты по умолчанию для новых портфелей ({@code default_currency}).
     */
    @Column(name = "default_currency", nullable = false, length = 3)
    private String defaultCurrency = "RUB";

    /**
     * Часовой пояс пользователя ({@code timezone}).
     */
    @Column(name = "timezone", nullable = false, length = 50)
    private String timezone = "UTC";

    /**
     * Активна ли учётная запись ({@code active}).
     */
    @Column(name = "active", nullable = false)
    private boolean active = true;
}
