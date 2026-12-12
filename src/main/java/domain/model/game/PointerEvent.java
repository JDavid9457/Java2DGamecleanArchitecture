package domain.model.game;

import java.util.Objects;

/**
 * Something the player did with the mouse, at a point of the game picture
 * (in game pixels, not window pixels: the window may be scaled). Immutable.
 *
 * @param type what happened, not null
 * @param x    horizontal position in the game picture, 0 is its left edge
 * @param y    vertical position in the game picture, 0 is its top edge
 */
public record PointerEvent(Type type, int x, int y) {

    /** What the mouse did. */
    public enum Type {
        /** The pointer moved to this point. */
        MOVE,
        /** The main button was pressed at this point. */
        CLICK,
        /** The pointer moved to this point while the main button is held down. */
        DRAG,
        /** The main button was let go at this point. */
        RELEASE
    }

    /** @throws NullPointerException if type is null */
    public PointerEvent {
        Objects.requireNonNull(type, "type");
    }

    /** @return true if this is a click, false if the pointer only moved */
    public boolean isClick() {
        return type == Type.CLICK;
    }
}
