package domain.usecase.item;

import domain.model.game.ItemId;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** A $20 bill. Monsters sometimes drop one; a few lie around the world. */
public class Banknote extends Cash {

    private static final int AMOUNT = 20;

    public Banknote(Surroundings game) {
        super(game, AMOUNT, "objects/banknote");
        name = GameText.BANKNOTE;
    }

    @Override
    public ItemId id() {
        return ItemId.BANKNOTE;
    }
}
