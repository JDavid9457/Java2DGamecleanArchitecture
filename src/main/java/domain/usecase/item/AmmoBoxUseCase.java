package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Sold by the merchant: bullets for the pistol and the machine gun, straight into the pouch. */
public class AmmoBoxUseCase extends PickupUseCase {

    private static final String BULLETS_IMAGE = "objects/bullets";
    private static final int BULLETS = 30;
    private static final int PRICE = 25;

    public AmmoBoxUseCase(GameEvents events) {
        super(events);
        name = GameText.AMMO_BOX;
        image = Sprite.tile(BULLETS_IMAGE);
        description = GameText.itemDescription(name, GameText.AMMO_BOX_DESCRIPTION.with(BULLETS));
        price = PRICE;
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.BULLETS_GAINED.formatted(BULLETS));
        user.pouch().add(Ammo.BULLET, BULLETS);
    }

    @Override
    public ItemId id() {
        return ItemId.AMMO_BOX;
    }
}
