package domain.usecase.entity;

import java.util.HashSet;
import java.util.Set;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.exceptions.BusinessException;
import domain.model.text.GameText;
import domain.usecase.item.ItemUseCase;
import domain.usecase.world.CollisionCheckerUseCase;

/** The player's hands: picks up or uses the items of the map that they touch. */
class ItemPickerUseCase {

    private final Surroundings game;
    private final PlayerUseCase playerUseCase;
    // What the player could not pick up, or has just left there: not offered again until they step off it
    private final Set<ItemUseCase> notNow = new HashSet<>();

    /**
     * @param game          the place where the items lie, not null
     * @param playerUseCase who picks them up, not null
     */
    ItemPickerUseCase(Surroundings game, PlayerUseCase playerUseCase) {
        this.game = game;
        this.playerUseCase = playerUseCase;
    }

    /**
     * The player touches an item: it is picked up or, if it is a fixed one
     * and Enter was pressed, used where it is.
     *
     * @param index slot of the item on the current map, or NO_HIT
     */
    void touch(int index) {
        if (index == CollisionCheckerUseCase.NO_HIT) {
            notNow.clear();
            return;
        }
        ItemUseCase[] objects = game.world().objectsHere();
        ItemUseCase itemUseCase = objects[index];
        if (notNow.contains(itemUseCase)) {
            return; // Already told the player; do not repeat it every frame
        }
        try {
            if (itemUseCase.pickUp(playerUseCase)) {
                objects[index] = null;
            } else if (playerUseCase.isEnterPressed() && itemUseCase.interact(playerUseCase)) {
                playerUseCase.cancelAttack();
            }
        } catch (BusinessException e) {
            // The item stays on the map: the player can come back for it
            notNow.add(itemUseCase);
            game.events().showMessage(GameText.problem(e.error()).text());
        }
    }

    /**
     * Leaves something under the player's feet; they do not pick it up again until they step off it.
     *
     * @param itemUseCase not null, no longer in the inventory
     * @return false if there is no room left on this map: it is not there
     */
    boolean putDown(ItemUseCase itemUseCase) {
        itemUseCase.moveTo(playerUseCase.worldX(), playerUseCase.worldY());
        notNow.add(itemUseCase);
        return game.world().addObject(game.world().currentMap(), itemUseCase);
    }
}
