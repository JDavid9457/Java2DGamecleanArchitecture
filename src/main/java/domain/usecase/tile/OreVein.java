package domain.usecase.tile;

import java.util.Objects;

import domain.model.game.Material;
import domain.model.game.Ore;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Item;
import domain.usecase.item.Mineral;

/** A rock with something shining in it: the pickaxe, or a robot, gets it out. */
public class OreVein extends InteractiveTile {

    private static final int HITS_TO_BREAK = 6;

    private final Ore ore;

    /**
     * @param game the place, not null
     * @param ore  what is in it, not null
     * @param col  its tile
     * @param row  its tile
     */
    public OreVein(Surroundings game, Ore ore, int col, int row) {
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
    public boolean isCorrectItem(Player player) {
        return player.equipment().weapon().powerAgainst(Material.STONE) > 0;
    }

    /** @return what comes out of it, a new one each time */
    public Item mineral() {
        return new Mineral(events(), ore);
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
    public InteractiveTile getDestroyedForm() {
        int tile = game.dimensions().tileSize();
        return new Rubble(game, worldX / tile, worldY / tile);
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
