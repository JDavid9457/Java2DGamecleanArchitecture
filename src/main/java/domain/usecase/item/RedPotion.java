package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Heals some life when drunk from the inventory. */
public class RedPotion extends Potion {

    private static final String POTION_RED_IMAGE = "objects/potion_red";
    private static final int LIFE = 5;
    private static final int PRICE = 25;

    public RedPotion(Surroundings game) {
        super(game);
        name = GameText.RED_POTION;
        down1 = Sprite.tile(POTION_RED_IMAGE);
        description = GameText.itemDescription(name, GameText.RED_POTION_DESCRIPTION.formatted(LIFE));
        price = PRICE;
    }

    // With full life it would be wasted: it stays in the inventory for later
    @Override
    protected boolean isUsefulFor(Player player) {
        return player.life().current() < player.life().max();
    }

    @Override
    protected void refuse(Player player) {
        events().showDialogue(GameText.LIFE_ALREADY_FULL);
    }

    @Override
    protected void drink(Player player) {
        events().showDialogue(GameText.POTION_DRUNK.formatted(name, LIFE));
        player.life().restore(LIFE);
        events().playSound(SoundId.POWER_UP);
    }

    @Override
    public ItemId id() {
        return ItemId.RED_POTION;
    }
}
