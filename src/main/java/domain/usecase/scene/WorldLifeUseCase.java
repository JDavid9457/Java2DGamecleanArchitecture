package domain.usecase.scene;

import java.util.Objects;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.map.Region;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.time.GameClockUseCase;
import domain.usecase.world.RefugeUseCase;

/**
 * What tells one part of the world from another: its name when the player
 * comes in, the slimes that come out in their woods (and only there), and the
 * shots of the army base, heard from outside, louder the closer it is.
 */
public class WorldLifeUseCase {

    /** The most slimes there are near the player at the same time. */
    public static final int MOST_SLIMES = 6;
    /** One comes out every this many frames while there are fewer. */
    public static final int SLIME_EVERY_FRAMES = 4 * 60;
    /** The base is heard from this many tiles away. */
    public static final int BASE_HEARD_TILES = 16;
    private static final int NEAR_TILES = 16;
    // Between one practice of the base and the next, in frames
    private static final int QUIET_FRAMES = 5 * 60;
    private static final int MORE_QUIET_FRAMES = 5 * 60;
    private static final int BURST_SHOTS = 3;
    private static final int SHOT_FRAMES = 9;
    private static final int MISSILE_ONE_IN = 4;
    private static final int WORLD = GameMap.WORLD.ordinal();

    private final Surroundings game;
    private final GameClockUseCase clock;
    private final RandomGenerator random;
    private final HiddenPlacesUseCase hidden;
    // Null until the first one; not said again on coming back to it from the open country
    private Region lastNamed;
    private int framesToSlime = SLIME_EVERY_FRAMES;
    private int framesToNoise = QUIET_FRAMES;
    private int shotsLeft;

    /**
     * @param game   the game, not null
     * @param clock  the slimes sleep at night, not null
     * @param random where and when things happen, not null
     */
    public WorldLifeUseCase(Surroundings game, GameClockUseCase clock, RandomGenerator random) {
        this.game = Objects.requireNonNull(game, "game");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
        this.hidden = new HiddenPlacesUseCase(game, random);
    }

    /** One frame of play. */
    public void update() {
        if (game.world().currentMap() != WORLD) {
            return;
        }
        int tile = game.dimensions().tileSize();
        GridPoint player = RefugeUseCase.tileAt(tile, game.player().worldX() + tile / 2,
                game.player().worldY() + tile / 2);
        sayWhereTheyAre(player);
        raiseSlimes(player);
        soundTheBase(player);
    }

    private void sayWhereTheyAre(GridPoint player) {
        Region.at(player).filter(now -> now != lastNamed).ifPresent(now -> {
            game.events().showMessage(now.title().text());
            lastNamed = now;
        });
    }

    private void raiseSlimes(GridPoint player) {
        if (!Region.SLIME_WOODS.contains(player) || clock.daylight().playerLightShows() || --framesToSlime > 0) {
            return;
        }
        framesToSlime = SLIME_EVERY_FRAMES;
        GreenSlimeUseCase slime = new GreenSlimeUseCase(game);
        if (slimesAround() < MOST_SLIMES && hidden.place(slime, Region.SLIME_WOODS::contains)) {
            game.world().addMonster(WORLD, slime);
        }
    }

    private long slimesAround() {
        int near = NEAR_TILES * game.dimensions().tileSize();
        return Stream.of(game.world().monsters[WORLD]).filter(GreenSlimeUseCase.class::isInstance)
                .filter(slime -> Math.abs(slime.worldX() - game.player().worldX()) <= near
                        && Math.abs(slime.worldY() - game.player().worldY()) <= near)
                .count();
    }

    // Practice shots: only outside, to warn whoever comes near; inside, what is heard is what happens
    private void soundTheBase(GridPoint player) {
        int tiles = Region.ARMY_BASE.tilesTo(player);
        if (tiles == 0 || tiles > BASE_HEARD_TILES || --framesToNoise > 0) {
            return;
        }
        if (shotsLeft == 0 && random.nextInt(MISSILE_ONE_IN) == 0) {
            game.events().playSoundFrom(SoundId.MISSILE, tiles);
            framesToNoise = QUIET_FRAMES + random.nextInt(MORE_QUIET_FRAMES);
            return;
        }
        shotsLeft = shotsLeft == 0 ? BURST_SHOTS - 1 : shotsLeft - 1;
        game.events().playSoundFrom(SoundId.GUNSHOT, tiles);
        framesToNoise = shotsLeft > 0 ? SHOT_FRAMES : QUIET_FRAMES + random.nextInt(MORE_QUIET_FRAMES);
    }
}
