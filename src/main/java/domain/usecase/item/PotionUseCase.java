package domain.usecase.item;

import domain.contracts.ItemUser;
import domain.model.game.Ammo;
import domain.model.gateways.GameEvents;

/**
 * A potion or tonic: drunk from the inventory, it gives its power and leaves
 * an empty bottle in the pouch, ready to throw (B).
 */
public abstract class PotionUseCase extends ConsumableUseCase {

    protected PotionUseCase(GameEvents events) {
        super(events);
    }

    /** What drinking it does to the user. */
    protected abstract void drink(ItemUser user);

    @Override
    protected final void consume(ItemUser user) {
        drink(user);
        user.pouch().add(Ammo.BOTTLE, 1);
    }
}
