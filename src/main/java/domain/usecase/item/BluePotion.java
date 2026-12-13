package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.text.GameText;

/** Consumable: a blue bottle that gives back some mana when used from the inventory. */
public class BluePotion extends Consumable {

    private static final String IMAGE = "objects/potion_blue";
    private static final int MANA = 2;
    private static final int PRICE = 20;

    public BluePotion(GameContext game) {
        super(game);
        name = GameText.BLUE_POTION;
        down1 = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.BLUE_POTION_DESCRIPTION.formatted(MANA));
        price = PRICE;
    }

    @Override
    protected void consume(Player player) {
        events().showDialogue(GameText.MANA_POTION_DRUNK.formatted(name, MANA));
        player.mana().restore(MANA);
        events().playSound(SoundId.POWER_UP);
    }

    @Override
    public ItemId id() {
        return ItemId.BLUE_POTION;
    }
}
