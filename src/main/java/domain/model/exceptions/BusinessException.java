package domain.model.exceptions;

import java.util.Objects;

/**
 * A controlled error: the player tried something the rules do not allow
 * (buying without coins, carrying too much...). The game goes on; whoever
 * catches it tells the player {@link #getMessage()}.
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final BusinessErrorMessage error;

    /**
     * @param error which rule was broken, not null
     * @throws NullPointerException if error is null
     */
    public BusinessException(BusinessErrorMessage error) {
        super(Objects.requireNonNull(error, "error").message());
        this.error = error;
    }

    public BusinessErrorMessage error() {
        return error;
    }
}
