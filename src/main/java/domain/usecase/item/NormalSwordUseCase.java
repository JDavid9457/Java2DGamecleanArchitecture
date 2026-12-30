package domain.usecase.item;

import domain.model.character.Edge;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;

/** The weapon the player starts with. */
public class NormalSwordUseCase extends WeaponUseCase {

    private static final String SWORD_NORMAL_IMAGE = "objects/sword_normal";
    private static final String SWING_IMAGES = "player/boy_attack";
    private static final WeaponStats STATS = new WeaponStats(1, 34, 10);
    private static final int PRICE = 35;

    public NormalSwordUseCase(GameEvents events) {
        super(events, STATS, SWING_IMAGES);
        name = GameText.NORMAL_SWORD;
        image = Sprite.tile(SWORD_NORMAL_IMAGE);
        description = GameText.itemDescription(name, GameText.NORMAL_SWORD_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public Edge edge() {
        return Edge.SWORD;
    }

    @Override
    public ItemId id() {
        return ItemId.NORMAL_SWORD;
    }
}
