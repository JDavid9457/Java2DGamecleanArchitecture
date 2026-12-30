package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Three molotov cocktails, straight into the pouch. The merchant sells them, and some bandits carry them. */
public class MolotovPackUseCase extends PickupUseCase {

    private static final String IMAGE = "objects/molotovs";
    private static final int UNITS = 3;
    private static final int PRICE = 60;

    public MolotovPackUseCase(GameEvents events) {
        super(events);
        name = GameText.MOLOTOVS;
        image = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.MOLOTOVS_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.MOLOTOVS_GAINED.formatted(UNITS));
        user.pouch().add(Ammo.MOLOTOV, UNITS);
    }

    @Override
    public ItemId id() {
        return ItemId.MOLOTOVS;
    }
}
