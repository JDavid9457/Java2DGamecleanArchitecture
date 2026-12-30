package domain.model.game.gateway;

import domain.model.game.GameAction;
import domain.model.game.PointerEvent;

/**
 * What the player does: the keys, already translated into game actions, and
 * the mouse, already translated into points of the game picture.
 */
public interface InputPort {

    /**
     * @param action not null
     * @return true while the key for this action is held down
     */
    boolean isHeld(GameAction action);

    /** The oldest key press not yet handled, or null if there is none. */
    GameAction pollPressed();

    /**
     * The oldest mouse event not yet handled, or null if there is none.
     * Events outside the game picture (on the black bars) are never reported.
     */
    PointerEvent pollPointer();
}
