package domain.usecase.entity;

import domain.model.exceptions.BusinessException;
import domain.usecase.item.Item;
import domain.usecase.world.CollisionChecker;

/** The player's hands: picks up or uses the items of the map that they touch. */
class ItemPicker {

    private final Surroundings game;
    private final Player player;
    // The last item the player could not pick up: it is not offered again until the player steps off it
    private Item refusedItem;

    /**
     * @param game   the place where the items lie, not null
     * @param player who picks them up, not null
     */
    ItemPicker(Surroundings game, Player player) {
        this.game = game;
        this.player = player;
    }

    /**
     * The player touches an item: it is picked up or, if it is a fixed one
     * and Enter was pressed, used where it is.
     *
     * @param index slot of the item on the current map, or NO_HIT
     */
    void touch(int index) {
        if (index == CollisionChecker.NO_HIT) {
            refusedItem = null;
            return;
        }
        Item[] objects = game.world().objectsHere();
        Item item = objects[index];
        if (item == refusedItem) {
            return; // Already told the player; do not repeat it every frame
        }
        try {
            if (item.pickUp(player)) {
                objects[index] = null;
            } else if (player.isEnterPressed() && item.interact(player)) {
                player.cancelAttack();
            }
        } catch (BusinessException e) {
            // The item stays on the map: the player can come back for it
            refusedItem = item;
            game.events().showMessage(e.getMessage());
        }
    }
}
