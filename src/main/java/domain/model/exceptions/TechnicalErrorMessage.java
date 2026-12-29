package domain.model.exceptions;

/**
 * Things outside the game's rules that can fail: missing or broken files,
 * audio devices... Each error has a stable code for the logs.
 */
public enum TechnicalErrorMessage {

    IMAGE_NOT_FOUND("T001", "Image not found"),
    IMAGE_NOT_READABLE("T002", "Could not read image"),
    MAP_NOT_FOUND("T003", "Map file not found"),
    MAP_NOT_READABLE("T004", "Could not read map"),
    MAP_INVALID("T005", "Invalid map file"),
    SOUND_NOT_LOADED("T006", "Could not load sound"),
    SETTINGS_NOT_READ("T007", "Could not read the settings, using the defaults"),
    SETTINGS_NOT_SAVED("T008", "Could not save the settings"),
    FONT_NOT_LOADED("T009", "Could not load the font"),
    FONT_NOT_FOUND("T010", "Font not found"),
    SOUND_NOT_FOUND("T011", "Sound not found"),
    SAVE_NOT_READ("T012", "Could not read the saved game"),
    SAVE_DAMAGED("T013", "The saved game is damaged"),
    SAVE_NOT_WRITTEN("T014", "Could not save the game"),
    TEXTS_NOT_FOUND("T015", "The words of the language were not found"),
    TEXTS_NOT_READABLE("T016", "Could not read the words of the language");

    private final String code;
    private final String message;

    TechnicalErrorMessage(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }
}
