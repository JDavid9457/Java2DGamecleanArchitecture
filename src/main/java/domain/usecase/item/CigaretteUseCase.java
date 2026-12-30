package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Calms the nerves: mana back, for half a heart. */
public class CigaretteUseCase extends ConsumableUseCase {

    private static final String IMAGE = "objects/cigarette";
    private static final int PRICE = 10;

    public CigaretteUseCase(GameEvents events) {
        super(events);
        name = GameText.CIGARETTE;
        image = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.CIGARETTE_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected void consume(ItemUser user) {
        user.smoke();
    }

    @Override
    public ItemId id() {
        return ItemId.CIGARETTE;
    }
}
