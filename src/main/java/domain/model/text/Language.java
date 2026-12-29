package domain.model.text;

import java.util.stream.Stream;

/** The languages of the game: a new one is one line here and one file with its words. */
public enum Language {
    ENGLISH("en", "English"),
    SPANISH("es", "Español");

    /** The one of the first time the game runs. */
    public static final Language DEFAULT = ENGLISH;

    private final String code;
    private final String displayName;

    Language(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    /** @return its two letters: how it is saved and what its file is called */
    public String code() {
        return code;
    }

    /** @return its name, in the language itself, so that whoever speaks it can find it */
    public String displayName() {
        return displayName;
    }

    /** @return the one that many places after this one (or before, if negative); after the last comes the first */
    public Language step(int steps) {
        return values()[Math.floorMod(ordinal() + steps, values().length)];
    }

    /**
     * @param code as {@link #code()} gives it, not null
     * @throws IllegalArgumentException if no language has that code
     */
    public static Language parse(String code) {
        return Stream.of(values()).filter(language -> language.code.equals(code.trim())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown language: " + code));
    }
}
