package com.github.powfyy.investo.portfolio.internal.service;

import java.util.Set;

/** Новые бумаги на счёте или в целевой структуре категории. */
public record InstrumentsAdded(Set<Long> ids) {
    public InstrumentsAdded {
        ids = Set.copyOf(ids);
    }
}
