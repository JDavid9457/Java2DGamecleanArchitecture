package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** The computer of the houses, on a table: the game is saved in it too. */
public class Laptop extends SavePoint {

    private static final String LAPTOP_IMAGE = "objects/laptop";

    public Laptop(GameEvents events) {
        super(events);
        name = GameText.LAPTOP;
        image = Sprite.tile(LAPTOP_IMAGE);
    }

    @Override
    public ItemId id() {
        return ItemId.LAPTOP;
    }
}
