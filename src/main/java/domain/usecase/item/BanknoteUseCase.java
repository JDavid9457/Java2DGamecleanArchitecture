package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** A $20 bill. Monsters sometimes drop one; a few lie around the world. */
public class BanknoteUseCase extends CashUseCase {

    private static final int AMOUNT = 20;

    public BanknoteUseCase(GameEvents events) {
        super(events, AMOUNT, "objects/banknote");
        name = GameText.BANKNOTE;
    }

    @Override
    public ItemId id() {
        return ItemId.BANKNOTE;
    }
}
