package domain.usecase.item;

import domain.contracts.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.model.text.GameText;

/** A bottle of rum: a heart back, but the head spins; too many and it all comes up. The bottle is kept. */
public class Liquor extends Potion {

    private static final String IMAGE = "objects/liquor";
    private static final int PRICE = 24;

    public Liquor(GameEvents events) {
        super(events);
        name = GameText.LIQUOR;
        image = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.LIQUOR_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected void drink(ItemUser user) {
        user.drinkLiquor();
    }

    @Override
    public ItemId id() {
        return ItemId.LIQUOR;
    }
}
