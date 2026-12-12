package domain.model.exceptions;

import java.util.Objects;

/**
 * A controlled technical error, raised by the adapters (files, audio...).
 * Its message reads "[code] description: detail", for example
 * "[T001] Image not found: /res/objects/axe.png".
 */
public class TechnicalException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final TechnicalErrorMessage error;

    /**
     * @param error  what failed, not null
     * @param detail what it failed on (a file path...), not null
     * @throws NullPointerException if an argument is null
     */
    public TechnicalException(TechnicalErrorMessage error, String detail) {
        this(error, detail, null);
    }

    /**
     * @param error  what failed, not null
     * @param detail what it failed on (a file path...), not null
     * @param cause  the original exception, or null
     * @throws NullPointerException if error or detail is null
     */
    public TechnicalException(TechnicalErrorMessage error, String detail, Throwable cause) {
        super(describe(error, detail), cause);
        this.error = error;
    }

    public TechnicalErrorMessage error() {
        return error;
    }

    private static String describe(TechnicalErrorMessage error, String detail) {
        Objects.requireNonNull(error, "error");
        Objects.requireNonNull(detail, "detail");
        return "[" + error.code() + "] " + error.message() + ": " + detail;
    }
}
