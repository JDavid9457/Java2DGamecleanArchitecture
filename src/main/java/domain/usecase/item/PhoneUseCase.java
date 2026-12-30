package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Carried in the inventory, it gets into robots that have not noticed the player (key H). */
public class PhoneUseCase extends ItemUseCase {

    private static final String PHONE_IMAGE = "objects/phone";
    private static final int PRICE = 120;

    public PhoneUseCase(GameEvents events) {
        super(events);
        name = GameText.PHONE;
        image = Sprite.tile(PHONE_IMAGE);
        description = GameText.itemDescription(name, GameText.PHONE_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.PHONE;
    }
}
