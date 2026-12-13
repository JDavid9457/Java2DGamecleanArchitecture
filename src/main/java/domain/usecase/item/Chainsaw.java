package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.GameContext;
import domain.usecase.text.GameText;

/** Cuts trees much faster than the axe: each hit counts as three. Sold by the merchant. */
public class Chainsaw extends Weapon {

    private static final String CHAINSAW_IMAGE = "objects/chainsaw";
    private static final String SWING_IMAGES = "player/boy_saw";
    private static final WeaponStats STATS = new WeaponStats(3, 30, 3);
    private static final int WOOD_POWER = 3;
    private static final int PRICE = 300;

    public Chainsaw(GameContext game) {
        super(game, STATS, SWING_IMAGES);
        name = GameText.CHAINSAW;
        down1 = Sprite.tile(CHAINSAW_IMAGE);
        description = GameText.itemDescription(name, GameText.CHAINSAW_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public int powerAgainst(Material material) {
        return material == Material.WOOD ? WOOD_POWER : 0;
    }

    @Override
    public SoundId woodSound() {
        return SoundId.CHAINSAW;
    }

    @Override
    public ItemId id() {
        return ItemId.CHAINSAW;
    }
}
