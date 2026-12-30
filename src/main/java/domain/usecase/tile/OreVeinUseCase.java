package domain.usecase.tile;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.game.Material;
import domain.model.game.Ore;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.MineralUseCase;

/** A rock with something shining in it: the pickaxe, or a robot, gets it out. */
public class OreVeinUseCase extends InteractiveTileUseCase {

    private static final int HITS_TO_BREAK = 6;

    private final Ore ore;

    /**
     * @param game the place, not null
     * @param ore  what is in it, not null
     * @param col  its tile
     * @param row  its tile
     */
    public OreVeinUseCase(Surroundings game, Ore ore, int col, int row) {
        super(game, col, row);
        this.ore = Objects.requireNonNull(ore, "ore");
        useImage(Sprite.tile(picture(ore)));
        destructible = true;
        life().resetTo(HITS_TO_BREAK);
    }

    private static String picture(Ore ore) {
        return switch (ore) {
            case GOLD -> "tiles_interactive/vein_gold";
            case SILVER -> "tiles_interactive/vein_silver";
            case RUBY -> "tiles_interactive/vein_ruby";
        };
    }

    @Override
    public Material material() {
        return Material.STONE;
    }

    @Override
    public boolean isCorrectItem(PlayerUseCase playerUseCase) {
        return playerUseCase.equipment().weapon().powerAgainst(Material.STONE) > 0;
    }

    /** @return what comes out of it, a new one each time */
    public ItemUseCase mineral() {
        return new MineralUseCase(events(), ore);
    }

    /** What was in it stays on the floor. */
    @Override
    public void broken() {
        dropItem(mineral());
    }

    @Override
    public void playSe() {
        events().playSound(SoundId.CLANK);
    }

    @Override
    public InteractiveTileUseCase getDestroyedForm() {
        int tile = game.dimensions().tileSize();
        return new RubbleUseCase(game, worldX / tile, worldY / tile);
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(switch (ore) {
            case GOLD -> 0xFFD24A;
            case SILVER -> 0xDDE6F0;
            case RUBY -> 0xFF4A6A;
        });
    }
}
