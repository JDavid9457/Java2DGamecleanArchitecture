package domain.model.game;

import java.util.Objects;

/**
 * Sizes the game window can have, smallest first. All keep the 5:3 shape of
 * the game screen (20 x 12 tiles), so the picture is never stretched;
 * {@link #NORMAL} is the game drawn at its real size.
 */
public enum WindowSize {
    TINY(640, 384),
    SMALL(800, 480),
    NORMAL(960, 576),
    LARGE(1120, 672),
    EXTRA_LARGE(1280, 768),
    HUGE(1440, 864);

    /** Size used the first time the game runs. */
    public static final WindowSize DEFAULT = NORMAL;

    private static final String SEPARATOR = "x";

    private final int width;
    private final int height;

    WindowSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** @return width in pixels */
    public int width() {
        return width;
    }

    /** @return height in pixels */
    public int height() {
        return height;
    }

    /** @return how it is shown in the menu, for example "960 x 576" */
    public String label() {
        return width + " " + SEPARATOR + " " + height;
    }

    /** @return how it is saved, for example "960x576"; {@link #parse} reads it back */
    public String code() {
        return width + SEPARATOR + height;
    }

    /**
     * The size some steps bigger (positive) or smaller (negative). It stops at
     * the smallest and the biggest size instead of going round.
     *
     * @return the new size; this one if it is already at the limit
     */
    public WindowSize step(int steps) {
        WindowSize[] sizes = values();
        int index = Math.clamp((long) ordinal() + steps, 0, sizes.length - 1);
        return sizes[index];
    }

    /**
     * @param code a size as written by {@link #code()}, for example "960x576"
     * @return the window size with that code
     * @throws NullPointerException     if code is null
     * @throws IllegalArgumentException if no size has that code
     */
    public static WindowSize parse(String code) {
        Objects.requireNonNull(code, "code");
        String wanted = code.trim();
        for (WindowSize size : values()) {
            if (size.code().equals(wanted)) {
                return size;
            }
        }
        throw new IllegalArgumentException("Unknown window size: " + code);
    }
}
