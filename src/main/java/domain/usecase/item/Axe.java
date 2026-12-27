package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Material;
import domain.model.game.Sprite;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Weapon that can also cut trees, green or dry. */
public class Axe extends Weapon {

    private static final String AXE_IMAGE = "objects/axe";
    private static final String SWING_IMAGES = "player/boy_axe";
    private static final WeaponStats STATS = new WeaponStats(2, 30, 5);
    private static final int PRICE = 65;

    public Axe(Surroundings game) {
        super(game, STATS, SWING_IMAGES);
        name = GameText.AXE;
        down1 = Sprite.tile(AXE_IMAGE);
        description = GameText.itemDescription(name, GameText.AXE_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public int powerAgainst(Material material) {
        return material == Material.WOOD ? 1 : 0;
    }

    @Override
    public ItemId id() {
        return ItemId.AXE;
    }
}
