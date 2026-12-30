package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Three grenades, straight into the pouch. The merchant sells them, and some soldiers carry them. */
public class GrenadePackUseCase extends PickupUseCase {

    private static final String IMAGE = "objects/grenades";
    private static final int UNITS = 3;
    private static final int PRICE = 90;

    public GrenadePackUseCase(GameEvents events) {
        super(events);
        name = GameText.GRENADES;
        image = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.GRENADES_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.GRENADES_GAINED.formatted(UNITS));
        user.pouch().add(Ammo.GRENADE, UNITS);
    }

    @Override
    public ItemId id() {
        return ItemId.GRENADES;
    }
}
