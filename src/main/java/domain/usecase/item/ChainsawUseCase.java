package domain.usecase.item;

import java.util.Optional;

import domain.model.character.Edge;
import domain.model.game.ItemId;
import domain.model.game.Material;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.SwingTiming;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;

/**
 * Cuts trees much faster than the axe: each hit counts as three. It is heavy
 * (slow swings, slower walking) and after three trees it gets too hot: it
 * does not cut again until it cools down, five seconds later. Sold by the merchant.
 */
public class ChainsawUseCase extends WeaponUseCase {

    private static final String CHAINSAW_IMAGE = "objects/chainsaw";
    private static final String SWING_IMAGES = "player/boy_saw";
    private static final WeaponStats STATS = new WeaponStats(3, 30, 3);
    private static final int WOOD_POWER = 3;
    private static final int PRICE = 300;
    private static final SwingTiming HEAVY = new SwingTiming(14, 40);
    private static final int SLOWDOWN = 1;
    private static final int TREES_TO_OVERHEAT = 3;
    private static final int COOLING_FRAMES = 5 * 60;

    private final OverheatUseCase heat = new OverheatUseCase(TREES_TO_OVERHEAT, COOLING_FRAMES);

    public ChainsawUseCase(GameEvents events) {
        super(events, STATS, SWING_IMAGES);
        name = GameText.CHAINSAW;
        image = Sprite.tile(CHAINSAW_IMAGE);
        description = GameText.itemDescription(name, GameText.CHAINSAW_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public int powerAgainst(Material material) {
        return material == Material.WOOD ? WOOD_POWER : 0;
    }

    @Override
    public SwingTiming swingTiming() {
        return HEAVY;
    }

    @Override
    public int slowdown() {
        return SLOWDOWN;
    }

    @Override
    public Optional<OverheatUseCase> overheat() {
        return Optional.of(heat);
    }

    @Override
    public SoundId woodSound() {
        return SoundId.CHAINSAW;
    }

    @Override
    public Edge edge() {
        return Edge.CUTTING;
    }

    @Override
    public ItemId id() {
        return ItemId.CHAINSAW;
    }
}
