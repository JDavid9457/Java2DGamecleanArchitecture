package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** The computer of the houses, on a table: the game is saved in it too. */
public class LaptopUseCase extends SavePointUseCase {

    private static final String LAPTOP_IMAGE = "objects/laptop";

    public LaptopUseCase(GameEvents events) {
        super(events);
        name = GameText.LAPTOP;
        image = Sprite.tile(LAPTOP_IMAGE);
    }

    @Override
    public ItemId id() {
        return ItemId.LAPTOP;
    }
}
