package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.model.text.StoryText;

/** No shield at all: it neither protects nor can be raised. It is never in the inventory. */
public class NoShieldUseCase extends ShieldUseCase {

    public NoShieldUseCase(GameEvents events) {
        super(events, 0);
        name = StoryText.NO_SHIELD;
        description = GameText.itemDescription(name, StoryText.NO_SHIELD_DESCRIPTION);
        image = Sprite.tile("objects/no_shield");
    }

    @Override
    public boolean canBeRaised() {
        return false;
    }

    @Override
    public ItemId id() {
        return ItemId.NO_SHIELD;
    }
}
