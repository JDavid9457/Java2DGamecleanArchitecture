package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** A $20 bill. Monsters sometimes drop one; a few lie around the world. */
public class Banknote extends Cash {

    private static final int AMOUNT = 20;

    public Banknote(GameEvents events) {
        super(events, AMOUNT, "objects/banknote");
        name = GameText.BANKNOTE;
    }

    @Override
    public ItemId id() {
        return ItemId.BANKNOTE;
    }
}
