package com.github.powfyy.investo.portfolio.api.rest;

import com.github.powfyy.investo.portfolio.api.rest.dto.InstrumentDto;
import com.github.powfyy.investo.portfolio.api.rest.dto.ListingDto;
import com.github.powfyy.investo.portfolio.internal.entity.instrument.InstrumentEntity;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentListingRepository;
import com.github.powfyy.investo.portfolio.internal.repository.instrument.InstrumentRepository;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Поиск инструментов и режимов торгов в локальном справочнике без обращения к бирже.
 */
@RestController
@RequestMapping("/instruments")
@RequiredArgsConstructor
public class InstrumentController {

    private final InstrumentRepository instruments;
    private final InstrumentListingRepository listings;

    /**
     * Ищет активные инструменты по фрагменту названия, тикера или ISIN без учёта регистра.
     *
     * @param query поисковая строка
     * @param page номер страницы с нуля
     * @param size число результатов на странице от 1 до 100
     * @return страница результатов, начиная с точных совпадений по тикеру
     */
    @GetMapping
    public List<InstrumentDto> search(@RequestParam @NotBlank @Size(max = 500) String query,
                                      @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
                                      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return instruments.search(query.strip(), PageRequest.of(page, size)).stream().map(this::dto).toList();
    }

    /**
     * Возвращает карточку инструмента по идентификатору, включая неактивные инструменты.
     */
    @GetMapping("/{id}")
    public InstrumentDto get(@PathVariable Long id) {
        return instruments.findById(id).map(this::dto)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * Возвращает действующие режимы торгов и размер лота для каждого из них.
     */
    @GetMapping("/{id}/listings")
    public List<ListingDto> listings(@PathVariable Long id) {
        get(id);
        return listings.findByInstrumentIdAndActiveTrue(id).stream()
            .map(l -> new ListingDto(l.getId(), l.getExchange(), l.getBoardId(), l.getSecId(),
                l.getTradingCurrency(), l.getLotSize(), l.isPrimary())).toList();
    }

    private InstrumentDto dto(InstrumentEntity i) {
        return new InstrumentDto(i.getId(), i.getTicker(), i.getIsin(), i.getName(), i.getType().name(), i.getCurrency());
    }
}
