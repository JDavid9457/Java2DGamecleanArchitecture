package domain.model.menu;

import java.util.Objects;

import domain.model.geometry.Box;

/**
 * A part of a menu the mouse can use, where the screen drew it (in game
 * pixels). Immutable. Created with {@link #option}, {@link #slider} or
 * {@link #step}.
 *
 * @param option the menu row it belongs to (the same number as UiStateUseCase.selectedOption)
 * @param box    where it is, not null
 * @param kind   what the mouse does with it, not null
 * @param steps  for {@link Kind#STEP}: how much one click changes the value; 0 otherwise
 */
public record MenuArea(int option, Box box, Kind kind, int steps) {

    /** What the mouse does with an area. */
    public enum Kind {
        /** Pointing selects the row, clicking chooses it (like ENTER). */
        OPTION,
        /** A bar: clicking or dragging sets its value from where the pointer is. */
        SLIDER,
        /** An arrow: clicking changes the value of the row by some steps (like LEFT / RIGHT). */
        STEP
    }

    /** @throws NullPointerException if box or kind is null */
    public MenuArea {
        Objects.requireNonNull(box, "box");
        Objects.requireNonNull(kind, "kind");
    }

    /** @return an area that selects and chooses the row */
    public static MenuArea option(int option, Box box) {
        return new MenuArea(option, box, Kind.OPTION, 0);
    }

    /** @return a bar whose value follows the pointer */
    public static MenuArea slider(int option, Box box) {
        return new MenuArea(option, box, Kind.SLIDER, 0);
    }

    /** @return an arrow that changes the value of the row by {@code steps} per click */
    public static MenuArea step(int option, Box box, int steps) {
        return new MenuArea(option, box, Kind.STEP, steps);
    }

    /** @return true if the point is inside the area */
    public boolean contains(int x, int y) {
        return box.contains(x, y);
    }

    /**
     * The value of a slider at a horizontal position: the bar is split in
     * {@code max} equal parts and any point inside a part gives that part
     * (the first part is 1). Left of the bar gives 0, right of it {@code max}.
     *
     * @param x   horizontal position of the pointer, in game pixels
     * @param max the biggest value, &gt; 0
     * @return 0..max
     * @throws IllegalArgumentException if max is not positive
     */
    public int levelAt(int x, int max) {
        if (max <= 0) {
            throw new IllegalArgumentException("max must be > 0 but was " + max);
        }
        if (x < box.x() || box.width() == 0) {
            return 0;
        }
        long level = (long) (x - box.x()) * max / box.width() + 1;
        return (int) Math.min(level, max);
    }
}
