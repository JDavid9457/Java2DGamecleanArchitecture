package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Charges for the laser gun, straight into the pouch. Robots that shut down leave one; the merchant sells them. */
public class BatteryUseCase extends PickupUseCase {

    private static final String BATTERY_IMAGE = "objects/battery";
    private static final int CHARGES = 10;
    private static final int PRICE = 60;

    public BatteryUseCase(GameEvents events) {
        super(events);
        name = GameText.BATTERY;
        image = Sprite.tile(BATTERY_IMAGE);
        description = GameText.itemDescription(name, GameText.BATTERY_DESCRIPTION.with(CHARGES));
        price = PRICE;
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.CHARGES_GAINED.formatted(CHARGES));
        user.pouch().add(Ammo.BATTERY, CHARGES);
    }

    @Override
    public ItemId id() {
        return ItemId.BATTERY;
    }
}
