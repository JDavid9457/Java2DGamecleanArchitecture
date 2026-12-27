package domain.usecase.item;

import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Used once from the inventory, then it is gone (potions...). */
public abstract class Consumable extends Item {

    protected Consumable(Surroundings game) {
        super(game);
    }

    /** What it does to the player. */
    protected abstract void consume(Player player);

    /**
     * Whether it would do anything now. When not, it is not used up and
     * {@link #refuse(Player)} says why. By default it always is.
     */
    protected boolean isUsefulFor(Player player) {
        return true;
    }

    /** Tells the player why it is kept: nothing by default. */
    protected void refuse(Player player) {
        // Nothing to say
    }

    @Override
    public final void useFromInventory(Player player) {
        if (!isUsefulFor(player)) {
            refuse(player);
            return;
        }
        consume(player);
        if (amount() == 1) {
            player.speech().say(GameText.pick(GameText.LAST_ONE_LINES, RANDOM));
        }
        ItemBag.takeOne(player.inventory(), this);
    }

    // Alike ones go together in one slot
    @Override
    public boolean stacks() {
        return true;
    }
}
