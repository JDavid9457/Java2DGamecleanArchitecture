package domain.usecase.item;

import domain.model.game.Ammo;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/**
 * A potion or tonic: drunk from the inventory, it gives its power and leaves
 * an empty bottle in the pouch, ready to throw (B).
 */
public abstract class Potion extends Consumable {

    protected Potion(GameContext game) {
        super(game);
    }

    /** What drinking it does to the player. */
    protected abstract void drink(Player player);

    @Override
    protected final void consume(Player player) {
        drink(player);
        player.pouch().add(Ammo.BOTTLE, 1);
    }
}
