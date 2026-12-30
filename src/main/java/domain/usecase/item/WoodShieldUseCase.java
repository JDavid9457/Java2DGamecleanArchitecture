package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** The shield the player starts with. */
public class WoodShieldUseCase extends ShieldUseCase {

    private static final String SHIELD_WOOD_IMAGE = "objects/shield_wood";
    private static final int DEFENSE_VALUE = 1;
    private static final int PRICE = 30;

    public WoodShieldUseCase(GameEvents events) {
        super(events, DEFENSE_VALUE);
        name = GameText.WOOD_SHIELD;
        image = Sprite.tile(SHIELD_WOOD_IMAGE);
        description = GameText.itemDescription(name, GameText.WOOD_SHIELD_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.WOOD_SHIELD;
    }
}
