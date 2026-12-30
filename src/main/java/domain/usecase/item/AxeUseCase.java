package domain.usecase.item;

import domain.model.character.Edge;
import domain.model.game.ItemId;
import domain.model.game.Material;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;

/** Weapon that can also cut trees, green or dry. */
public class AxeUseCase extends WeaponUseCase {

    private static final String AXE_IMAGE = "objects/axe";
    private static final String SWING_IMAGES = "player/boy_axe";
    private static final WeaponStats STATS = new WeaponStats(2, 30, 5);
    private static final int PRICE = 65;

    public AxeUseCase(GameEvents events) {
        super(events, STATS, SWING_IMAGES);
        name = GameText.AXE;
        image = Sprite.tile(AXE_IMAGE);
        description = GameText.itemDescription(name, GameText.AXE_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public int powerAgainst(Material material) {
        return material == Material.WOOD ? 1 : 0;
    }

    @Override
    public Edge edge() {
        return Edge.CUTTING;
    }

    @Override
    public ItemId id() {
        return ItemId.AXE;
    }
}
