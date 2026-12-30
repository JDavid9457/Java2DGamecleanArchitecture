package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/**
 * Silent soles: whoever looks and listens (soldiers, robots) notices the
 * player only from much closer. Those that smell are not fooled. Selecting
 * them in the inventory puts them on or takes them off.
 */
public class BootsUseCase extends ItemUseCase {

    /** With them on, how far the player is noticed is multiplied by this. */
    public static final double NOTICEABILITY = 0.5;
    private static final String BOOTS_IMAGE = "objects/boots";
    private static final int PRICE = 120;

    public BootsUseCase(GameEvents events) {
        super(events);
        name = GameText.BOOTS;
        image = Sprite.tile(BOOTS_IMAGE);
        description = GameText.itemDescription(name, GameText.BOOTS_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public void useFromInventory(ItemUser user) {
        user.wear(this);
    }

    @Override
    public ItemId id() {
        return ItemId.BOOTS;
    }
}
