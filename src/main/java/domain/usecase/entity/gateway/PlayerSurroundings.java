package domain.usecase.entity.gateway;

import domain.model.game.gateway.InputPort;
import domain.model.rules.gateway.CombatRules;
import domain.model.rules.gateway.DifficultyRules;
import domain.model.rules.gateway.LevelingRules;
import domain.usecase.item.ItemUseCase;
import domain.usecase.map.TileBreakerUseCase;

/**
 * What only the player needs, besides what every character sees: keys, rules,
 * tools and map events.
 */
public interface PlayerSurroundings extends Surroundings {

    /** @return the keys held now */
    InputPort input();

    /** @return how attack, defense and damage are worked out */
    CombatRules combatRules();

    /** @return when the player levels up and what they gain */
    LevelingRules levelingRules();

    /** @return how the enemies keep up with the player */
    DifficultyRules difficultyRules();

    /** @return the trees and rocks that tools break */
    TileBreakerUseCase tileBreaker();

    /** @return true if it is raining where the player is (indoors it never rains) */
    boolean isRainingHere();

    /** @return true while the player is busy with the phone: they neither move nor fight */
    boolean isPlayerBusy();

    /** Sets off what is under the player's feet: stairs, the pit, the healing pool... */
    void checkMapEvents();

    /** The robots that follow the player come to their side at once: they rode in the back. */
    void callCompanions();

    /**
     * Opens the workshop, where weapons are improved.
     *
     * @param first the weapon to begin with; not null, anything else is ignored
     */
    void openWorkshop(ItemUseCase first);

    /** Opens the list of slots to save the game. */
    void openSaveSlots();
}
