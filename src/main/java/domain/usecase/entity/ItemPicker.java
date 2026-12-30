package domain.usecase.entity;

import java.util.HashSet;
import java.util.Set;

import domain.contracts.Surroundings;
import domain.model.exceptions.BusinessException;
import domain.model.text.GameText;
import domain.usecase.item.Item;
import domain.usecase.world.CollisionChecker;

/** The player's hands: picks up or uses the items of the map that they touch. */
class ItemPicker {

    private final Surroundings game;
    private final Player player;
    // What the player could not pick up, or has just left there: not offered again until they step off it
    private final Set<Item> notNow = new HashSet<>();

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
            notNow.clear();
            return;
        }
        Item[] objects = game.world().objectsHere();
        Item item = objects[index];
        if (notNow.contains(item)) {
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
            notNow.add(item);
            game.events().showMessage(GameText.problem(e.error()).text());
        }
    }

    /**
     * Leaves something under the player's feet; they do not pick it up again until they step off it.
     *
     * @param item not null, no longer in the inventory
     * @return false if there is no room left on this map: it is not there
     */
    boolean putDown(Item item) {
        item.moveTo(player.worldX(), player.worldY());
        notNow.add(item);
        return game.world().addObject(game.world().currentMap(), item);
    }
}
