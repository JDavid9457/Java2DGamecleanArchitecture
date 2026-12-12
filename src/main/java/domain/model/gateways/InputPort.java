package domain.model.gateways;

import domain.model.game.GameAction;

/** The keys the player presses, already translated into game actions. */
public interface InputPort {

    /**
     * @param action not null
     * @return true while the key for this action is held down
     */
    boolean isHeld(GameAction action);

    /** The oldest key press not yet handled, or null if there is none. */
    GameAction pollPressed();
}
