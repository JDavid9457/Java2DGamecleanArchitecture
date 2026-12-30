package domain.usecase.item;

import domain.model.character.Edge;
import domain.model.game.ItemId;
import domain.model.game.Material;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;

/** A tool that breaks rocks; as a weapon it is weak. */
public class PickaxeUseCase extends WeaponUseCase {

    private static final String PICKAXE_IMAGE = "objects/pickaxe";
    private static final String SWING_IMAGES = "player/boy_pick";
    private static final WeaponStats STATS = new WeaponStats(1, 30, 2);
    private static final int PRICE = 80;

    public PickaxeUseCase(GameEvents events) {
        super(events, STATS, SWING_IMAGES);
        name = GameText.PICKAXE;
        image = Sprite.tile(PICKAXE_IMAGE);
        description = GameText.itemDescription(name, GameText.PICKAXE_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public int powerAgainst(Material material) {
        return material == Material.STONE ? 1 : 0;
    }

    @Override
    public Edge edge() {
        return Edge.SPIKE;
    }

    @Override
    public ItemId id() {
        return ItemId.PICKAXE;
    }
}
