package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** A speed tonic: for fifteen seconds the player runs twice as fast. */
public class BluePotionUseCase extends PotionUseCase {

    private static final String IMAGE = "objects/potion_blue";
    private static final int SECONDS = 15;
    private static final int PRICE = 45;

    public BluePotionUseCase(GameEvents events) {
        super(events);
        name = GameText.BLUE_POTION;
        image = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.BLUE_POTION_DESCRIPTION.with(SECONDS));
        price = PRICE;
    }

    @Override
    protected void drink(ItemUser user) {
        events().showDialogue(GameText.HASTE_DRUNK.formatted(name, SECONDS));
        user.hasten(SECONDS * 60);
        events().playSound(SoundId.POWER_UP);
    }

    @Override
    public ItemId id() {
        return ItemId.BLUE_POTION;
    }
}
