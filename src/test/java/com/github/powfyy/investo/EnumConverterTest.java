package com.github.powfyy.investo;

import com.github.powfyy.investo.portfolio.internal.entity.enumeration.TransactionType;
import com.github.powfyy.investo.portfolio.internal.entity.enumeration.converter.TransactionTypeConverter;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.DividendStatus;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.InstrumentType;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.converter.DividendStatusConverter;
import com.github.powfyy.investo.portfolio.internal.instrument.entity.enumeration.converter.InstrumentTypeConverter;
import jakarta.persistence.AttributeConverter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EnumConverterTest {

    @Test
    void convertersMatchSchema() {
        check(new InstrumentTypeConverter(), InstrumentType.values(), 3);
        check(new TransactionTypeConverter(), TransactionType.values(), 14);
        check(new DividendStatusConverter(), DividendStatus.values(), 5);
        // The transaction constraint requires instrument, quantity and price for these IDs.
        assertEquals(1, TransactionType.BUY.getId());
        assertEquals(2, TransactionType.SELL.getId());
    }

    private <E> void check(AttributeConverter<E, Integer> converter, E[] values, int maxId) {
        assertEquals(maxId, values.length);
        for (int id = 1; id <= maxId; id++) {
            E value = converter.convertToEntityAttribute(id);
            assertEquals(id, converter.convertToDatabaseColumn(value));
        }
        assertNull(converter.convertToDatabaseColumn(null));
        assertNull(converter.convertToEntityAttribute(null));
        assertThrows(IllegalStateException.class, () -> converter.convertToEntityAttribute(maxId + 1));
    }
}
