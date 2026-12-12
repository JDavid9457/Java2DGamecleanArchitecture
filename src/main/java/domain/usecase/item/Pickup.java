package domain.usecase.item;

import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/** Works as soon as it is touched and never goes to the inventory (coins, hearts...). */
public abstract class Pickup extends Item {

    protected Pickup(GameContext game) {
        super(game);
    }

    /** What it gives the player. */
    protected abstract void applyTo(Player player);

    @Override
    public final boolean pickUp(Player player) {
        applyTo(player);
        return true;
    }
}
