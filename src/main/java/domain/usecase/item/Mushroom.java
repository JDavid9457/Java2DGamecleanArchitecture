package domain.usecase.item;

import domain.contracts.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.model.text.GameText;

/** A strange mushroom: whoever eats it sees colours and things that are not there, and their mana comes back. */
public class Mushroom extends Consumable {

    private static final String IMAGE = "objects/mushroom";
    private static final int PRICE = 40;

    public Mushroom(GameEvents events) {
        super(events);
        name = GameText.MUSHROOM;
        image = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.MUSHROOM_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected void consume(ItemUser user) {
        user.hallucinate();
    }

    @Override
    public ItemId id() {
        return ItemId.MUSHROOM;
    }
}
