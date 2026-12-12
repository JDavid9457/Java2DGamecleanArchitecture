package domain.usecase.item;

import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/** Used once from the inventory, then it is gone (potions...). */
public abstract class Consumable extends Item {

    protected Consumable(GameContext game) {
        super(game);
    }

    /** What it does to the player. */
    protected abstract void consume(Player player);

    @Override
    public final void useFromInventory(Player player) {
        consume(player);
        player.inventory().remove(this);
    }
}
