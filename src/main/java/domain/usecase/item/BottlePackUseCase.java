package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Sold by the merchant: five bottles to throw, straight into the pouch. */
public class BottlePackUseCase extends PickupUseCase {

    private static final String PACK_IMAGE = "objects/bottle_pack";
    private static final int BOTTLES = 5;
    private static final int PRICE = BOTTLES * EmptyBottleUseCase.PRICE;

    public BottlePackUseCase(GameEvents events) {
        super(events);
        name = GameText.BOTTLE_PACK;
        image = Sprite.tile(PACK_IMAGE);
        description = GameText.itemDescription(name, GameText.BOTTLE_PACK_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.BOTTLES_GAINED.formatted(BOTTLES));
        user.pouch().add(Ammo.BOTTLE, BOTTLES);
    }

    @Override
    public ItemId id() {
        return ItemId.BOTTLE_PACK;
    }
}
