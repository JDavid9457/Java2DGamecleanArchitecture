package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;
import domain.model.text.StoryText;

/** No weapon at all: whoever wakes up with nothing. It is never in the inventory. */
public class BareHandsUseCase extends WeaponUseCase {

    private static final WeaponStats STATS = new WeaponStats(0, 1, 0);

    public BareHandsUseCase(GameEvents events) {
        super(events, STATS, "player/boy_attack");
        name = StoryText.BARE_HANDS;
        description = GameText.itemDescription(name, StoryText.BARE_HANDS_DESCRIPTION);
        image = Sprite.tile("objects/bare_hands");
    }

    @Override
    public boolean canFight() {
        return false;
    }

    @Override
    public ItemId id() {
        return ItemId.BARE_HANDS;
    }
}
