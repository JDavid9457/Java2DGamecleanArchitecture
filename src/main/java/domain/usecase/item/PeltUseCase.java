package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** The skin of a wolf: it is good for selling. */
public class PeltUseCase extends ItemUseCase {

    private static final int PRICE = 60;

    public PeltUseCase(GameEvents events) {
        super(events);
        name = GameText.PELT;
        description = GameText.itemDescription(name, GameText.PELT_DESCRIPTION);
        image = Sprite.tile("objects/pelt");
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.PELT;
    }
}
