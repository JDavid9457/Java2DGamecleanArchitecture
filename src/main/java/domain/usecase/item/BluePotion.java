package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** A speed tonic: for fifteen seconds the player runs twice as fast. */
public class BluePotion extends Potion {

    private static final String IMAGE = "objects/potion_blue";
    private static final int SECONDS = 15;
    private static final int PRICE = 45;

    public BluePotion(Surroundings game) {
        super(game);
        name = GameText.BLUE_POTION;
        down1 = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.BLUE_POTION_DESCRIPTION.formatted(SECONDS));
        price = PRICE;
    }

    @Override
    protected void drink(Player player) {
        events().showDialogue(GameText.HASTE_DRUNK.formatted(name, SECONDS));
        player.hasten(SECONDS * 60);
        events().playSound(SoundId.POWER_UP);
    }

    @Override
    public ItemId id() {
        return ItemId.BLUE_POTION;
    }
}
