package domain.model.exceptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;

import org.junit.jupiter.api.Test;

class ExceptionsTest {

    @Test
    void aBusinessExceptionCarriesThePlayerMessage() {
        BusinessException error = new BusinessException(BusinessErrorMessage.NOT_ENOUGH_COINS);
        assertSame(BusinessErrorMessage.NOT_ENOUGH_COINS, error.error());
        assertEquals("You need more coin to buy that!", error.getMessage());
    }

    @Test
    void aTechnicalExceptionSaysCodeDescriptionAndDetail() {
        IOException cause = new IOException("disk error");
        TechnicalException error = new TechnicalException(TechnicalErrorMessage.MAP_NOT_READABLE, "/res/maps/x.txt", cause);
        assertSame(TechnicalErrorMessage.MAP_NOT_READABLE, error.error());
        assertEquals("[T004] Could not read map: /res/maps/x.txt", error.getMessage());
        assertSame(cause, error.getCause());
    }

    @Test
    void aTechnicalExceptionMayHaveNoCause() {
        assertNull(new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_FOUND, "a.png").getCause());
    }

    @Test
    void nullsAreRejected() {
        assertThrows(NullPointerException.class, () -> new BusinessException(null));
        assertThrows(NullPointerException.class, () -> new TechnicalException(null, "x"));
        assertThrows(NullPointerException.class, () -> new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_FOUND, null));
    }

    @Test
    void everyCodeIsUnique() {
        assertEquals(BusinessErrorMessage.values().length,
                new HashSet<>(Arrays.stream(BusinessErrorMessage.values()).map(BusinessErrorMessage::code).toList()).size());
        assertEquals(TechnicalErrorMessage.values().length,
                new HashSet<>(Arrays.stream(TechnicalErrorMessage.values()).map(TechnicalErrorMessage::code).toList()).size());
    }
}
