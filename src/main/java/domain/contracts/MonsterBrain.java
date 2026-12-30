package domain.contracts;

import domain.usecase.monster.Monster;

/**
 * How a monster decides what to do (Strategy): every frame the monster asks
 * its brain, and the brain moves it with the actions {@link Monster} offers.
 * Each monster has its own brain, so a brain may remember things (for
 * example, that it is chasing the player).
 */
public interface MonsterBrain {

    /**
     * Decides this frame's move: where to face, whether to throw something.
     * The monster then walks that way if nothing blocks it.
     *
     * @param monster the monster that thinks, not null
     */
    void think(Monster monster);

    /**
     * The player has just hurt the monster. Does nothing by default.
     *
     * @param monster the monster that was hurt, not null
     */
    default void hurt(Monster monster) {
    }

    /**
     * The player has fired a gun near enough to be heard. Does nothing by default.
     *
     * @param monster the monster that heard it, not null
     */
    default void hear(Monster monster) {
    }
}
