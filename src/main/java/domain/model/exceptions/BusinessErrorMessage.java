package domain.model.exceptions;

/**
 * The rules of the game a player can break. Each error has a stable code
 * (for logs and tests) and the message shown to the player.
 */
public enum BusinessErrorMessage {

    NOT_ENOUGH_COINS("B001", "You need more coin to buy that!"),
    INVENTORY_FULL("B002", "Your inventory is full!"),
    ITEM_EQUIPPED("B003", "You cannot sell an equipped item!"),
    CANNOT_USE("B004", "You cannot use that!"),
    SAVE_FROM_NEWER_VERSION("B005", "This game was saved by a newer version of the game."),
    NOTHING_TO_SELL("B006", "You have none left to sell!");

    private final String code;
    private final String message;

    BusinessErrorMessage(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String code() {
        return code;
    }

    /** Text for the player. */
    public String message() {
        return message;
    }
}
