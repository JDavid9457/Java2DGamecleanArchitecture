package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.gateway.GameEvents;

/** Works as soon as it is touched and never goes to the inventory (coins, hearts...). */
public abstract class PickupUseCase extends ItemUseCase {

    protected PickupUseCase(GameEvents events) {
        super(events);
    }

    /** What it gives the user. */
    protected abstract void applyTo(ItemUser user);

    @Override
    public final boolean pickUp(ItemUser user) {
        applyTo(user);
        return true;
    }
}
