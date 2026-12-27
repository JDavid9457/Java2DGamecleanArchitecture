package domain.usecase.item;

import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** Used once from the inventory, then it is gone (potions...). */
public abstract class Consumable extends Item {

    protected Consumable(GameEvents events) {
        super(events);
    }

    /** What it does to the user. */
    protected abstract void consume(ItemUser user);

    /**
     * Whether it would do anything now. When not, it is not used up and
     * {@link #refuse(ItemUser)} says why. By default it always is.
     */
    protected boolean isUsefulFor(ItemUser user) {
        return true;
    }

    /** Tells the player why it is kept: nothing by default. */
    protected void refuse(ItemUser user) {
        // Nothing to say
    }

    @Override
    public final void useFromInventory(ItemUser user) {
        if (!isUsefulFor(user)) {
            refuse(user);
            return;
        }
        consume(user);
        if (amount() == 1) {
            user.sayOneOf(GameText.LAST_ONE_LINES);
        }
        ItemBag.takeOne(user.inventory(), this);
    }

    // Alike ones go together in one slot
    @Override
    public boolean stacks() {
        return true;
    }
}
