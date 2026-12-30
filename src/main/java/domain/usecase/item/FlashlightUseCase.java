package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/**
 * Carried in the inventory, it lights itself at night outside: the player
 * sees much farther, and the zombies do not dare run at them.
 */
public class FlashlightUseCase extends ItemUseCase {

    private static final String FLASHLIGHT_IMAGE = "objects/flashlight";
    private static final int PRICE = 60;

    public FlashlightUseCase(GameEvents events) {
        super(events);
        name = GameText.FLASHLIGHT;
        image = Sprite.tile(FLASHLIGHT_IMAGE);
        description = GameText.itemDescription(name, GameText.FLASHLIGHT_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.FLASHLIGHT;
    }
}
