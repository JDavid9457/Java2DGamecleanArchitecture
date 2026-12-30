package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Lying around: picked up on touch, one more bottle to throw (B). */
public class EmptyBottleUseCase extends PickupUseCase {

    /** What a single empty bottle costs; selling it gives half. */
    public static final int PRICE = 6;

    private static final String BOTTLE_IMAGE = "objects/bottle";

    public EmptyBottleUseCase(GameEvents events) {
        super(events);
        name = GameText.BOTTLE;
        image = Sprite.tile(BOTTLE_IMAGE);
        description = GameText.itemDescription(name, GameText.BOTTLE_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.BOTTLE_GAINED.text());
        user.pouch().add(Ammo.BOTTLE, 1);
    }

    @Override
    public ItemId id() {
        return ItemId.EMPTY_BOTTLE;
    }
}
