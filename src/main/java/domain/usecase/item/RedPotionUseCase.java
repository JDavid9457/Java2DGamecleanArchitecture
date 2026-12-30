package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Heals some life when drunk from the inventory. */
public class RedPotionUseCase extends PotionUseCase {

    private static final String POTION_RED_IMAGE = "objects/potion_red";
    private static final int LIFE_PER_HEART = 2;
    private static final int LIFE = 6;
    private static final int PRICE = 25;

    public RedPotionUseCase(GameEvents events) {
        super(events);
        name = GameText.RED_POTION;
        image = Sprite.tile(POTION_RED_IMAGE);
        description = GameText.itemDescription(name, GameText.RED_POTION_DESCRIPTION.with(LIFE / LIFE_PER_HEART));
        price = PRICE;
    }

    // With full life it would be wasted: it stays in the inventory for later
    @Override
    protected boolean isUsefulFor(ItemUser user) {
        return user.life().current() < user.life().max();
    }

    @Override
    protected void refuse(ItemUser user) {
        events().showDialogue(GameText.LIFE_ALREADY_FULL.text());
    }

    @Override
    protected void drink(ItemUser user) {
        events().showDialogue(GameText.POTION_DRUNK.formatted(name, LIFE / LIFE_PER_HEART));
        user.life().restore(LIFE);
        events().playSound(SoundId.POWER_UP);
    }

    @Override
    public ItemId id() {
        return ItemId.RED_POTION;
    }
}
