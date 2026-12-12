package infrastructure.drivenadapters.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicReference;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import org.junit.jupiter.api.Test;

class ClasspathResourceTest {

    private static final String EXISTING = "/res/test/not_an_image.png";
    private static final String MISSING = "/res/test/does_not_exist.txt";
    private static final ClasspathResource.Errors ERRORS = new ClasspathResource.Errors(
            TechnicalErrorMessage.MAP_NOT_FOUND, TechnicalErrorMessage.MAP_NOT_READABLE);

    @Test
    void handsTheContentToTheReader() {
        String text = ClasspathResource.read(EXISTING, ERRORS, stream -> new String(stream.readAllBytes()));

        assertTrue(text.startsWith("this is not a png"));
    }

    @Test
    void aMissingResourceRaisesTheNotFoundError() {
        TechnicalException error = assertThrows(TechnicalException.class,
                () -> ClasspathResource.read(MISSING, ERRORS, stream -> 1));

        assertEquals(TechnicalErrorMessage.MAP_NOT_FOUND, error.error());
        assertEquals("[T003] Map file not found: " + MISSING, error.getMessage());
    }

    @Test
    void aCheckedExceptionOfTheReaderBecomesTheNotReadableError() {
        IOException cause = new IOException("broken");

        TechnicalException error = assertThrows(TechnicalException.class,
                () -> ClasspathResource.read(EXISTING, ERRORS, stream -> { throw cause; }));

        assertEquals(TechnicalErrorMessage.MAP_NOT_READABLE, error.error());
        assertSame(cause, error.getCause());
    }

    @Test
    void aRuntimeExceptionOfTheReaderPassesThroughUnchanged() {
        TechnicalException own = new TechnicalException(TechnicalErrorMessage.MAP_INVALID, EXISTING);

        assertSame(own, assertThrows(TechnicalException.class,
                () -> ClasspathResource.read(EXISTING, ERRORS, stream -> { throw own; })));
    }

    @Test
    void theStreamIsClosedAfterReading() {
        AtomicReference<InputStream> used = new AtomicReference<>();
        ClasspathResource.read(EXISTING, ERRORS, stream -> {
            used.set(stream);
            return null;
        });

        assertThrows(IOException.class, () -> used.get().read());
    }

    @Test
    void errorsMustBeGiven() {
        assertThrows(NullPointerException.class,
                () -> new ClasspathResource.Errors(null, TechnicalErrorMessage.MAP_NOT_READABLE));
    }
}
