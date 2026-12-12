package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.text.GameText;

/** Consumable: heals some life when used from the inventory. */
public class RedPotion extends Consumable {

    private static final String POTION_RED_IMAGE = "objects/potion_red";
    private static final int LIFE = 5;
    private static final int PRICE = 25;

    public RedPotion(GameContext game) {
        super(game);
        name = GameText.RED_POTION;
        down1 = Sprite.tile(POTION_RED_IMAGE);
        description = GameText.itemDescription(name, GameText.RED_POTION_DESCRIPTION.formatted(LIFE));
        price = PRICE;
    }

    @Override
    protected void consume(Player player) {
        events().showDialogue(GameText.POTION_DRUNK.formatted(name, LIFE));
        player.life().restore(LIFE);
        events().playSound(SoundId.POWER_UP);
    }

    @Override
    public ItemId id() {
        return ItemId.RED_POTION;
    }
}
