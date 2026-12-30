package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Parts and tools: in the workshop, each one improves one number of a weapon for good. */
public class WeaponKitUseCase extends ItemUseCase {

    private static final String IMAGE = "objects/weapon_kit";
    private static final int PRICE = 240;

    public WeaponKitUseCase(GameEvents events) {
        super(events);
        name = GameText.WEAPON_KIT;
        image = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.WEAPON_KIT_DESCRIPTION);
        price = PRICE;
    }

    /** Opens the workshop, to choose what it improves: it is not used up until then. */
    @Override
    public void useFromInventory(ItemUser user) {
        user.openWorkshop();
    }

    @Override
    public ItemId id() {
        return ItemId.WEAPON_KIT;
    }
}
