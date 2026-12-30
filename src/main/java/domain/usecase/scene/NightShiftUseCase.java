package domain.usecase.scene;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.TileLocation;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.time.GameClockUseCase;
import domain.usecase.world.RefugeUseCase;

/**
 * What changes in the open when it gets dark. Everyone but the zombies goes
 * home (soldiers, robots, the old man...) and comes back at dawn; zombies
 * rise near the player, just out of sight, and go back under at dawn. Nobody
 * vanishes or appears in front of the player: only off screen.
 */
public class NightShiftUseCase {

    /** The most zombies that rise in one night at the same time. */
    public static final int MOST_RISEN = 6;
    /** A zombie rises every this many frames while there are fewer than {@link #MOST_RISEN}. */
    public static final int RISE_EVERY_FRAMES = 4 * 60;
    private static final int WORLD = GameMap.WORLD.ordinal();
    // They rise 11 or 12 tiles from the player: out of sight, but close enough to notice them
    private static final int NEAREST_RISE_TILES = 11;
    private static final int MORE_RISE_TILES = 2;
    private static final int RISE_TRIES = 20;

    // Someone gone home, and the place it left
    private record Away(EntityUseCase[] slots, int index, EntityUseCase who, int x, int y) {
    }

    private final Surroundings game;
    private final GameClockUseCase clock;
    private final RandomGenerator random;
    private final List<Away> away = new ArrayList<>();
    private final List<ZombieUseCase> risen = new ArrayList<>();
    private int framesToRise = RISE_EVERY_FRAMES;

    /**
     * @param game   the game, not null
     * @param random where zombies rise, not null
     */
    public NightShiftUseCase(Surroundings game, GameClockUseCase clock, RandomGenerator random) {
        this.game = Objects.requireNonNull(game, "game");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** One frame: at night sends people home and raises zombies; by day brings everything back. */
    public void update() {
        risen.removeIf(zombie -> !zombie.isAlive());
        if (clock.daylight().playerLightShows()) {
            sendHome(game.world().npcs[WORLD]);
            sendHome(game.world().monsters[WORLD]);
            riseZombies();
        } else {
            bringBack();
            putRisenToRest();
        }
    }

    /** Forgets the night: the world has just been placed again (new game, loaded game). */
    public void reset() {
        away.clear();
        risen.clear();
        framesToRise = RISE_EVERY_FRAMES;
    }

    /** @return how many zombies that rose tonight are still up */
    public int risenCount() {
        return risen.size();
    }

    /** @return how many have gone home for the night */
    public int awayCount() {
        return away.size();
    }

    private void sendHome(EntityUseCase[] slots) {
        for (int i = 0; i < slots.length; i++) {
            EntityUseCase who = slots[i];
            if (who != null && !who.comesOutAtNight() && !who.isDying() && !onScreen(who)) {
                away.add(new Away(slots, i, who, who.worldX(), who.worldY()));
                slots[i] = null;
                who.home().ifPresent(home -> goIn(who, home));
            }
        }
    }

    private void goIn(EntityUseCase who, TileLocation home) {
        EntityUseCase[] inside = game.world().npcs[home.map()];
        int place = freeSlot(inside);
        if (place >= 0) {
            inside[place] = who;
            who.moveTo(home.col() * game.dimensions().tileSize(), home.row() * game.dimensions().tileSize());
        }
    }

    // From their house, if they have one, to where they were
    private void comeOut(Away gone) {
        gone.who().home().ifPresent(home -> {
            EntityUseCase[] inside = game.world().npcs[home.map()];
            for (int i = 0; i < inside.length; i++) {
                if (inside[i] == gone.who()) {
                    inside[i] = null;
                }
            }
        });
        gone.who().moveTo(gone.x(), gone.y());
    }

    // At home, and the player is visiting
    private boolean isWithThePlayer(EntityUseCase who) {
        return who.home().map(TileLocation::map).filter(map -> map == game.world().currentMap()).isPresent();
    }

    private void bringBack() {
        for (Iterator<Away> it = away.iterator(); it.hasNext();) {
            Away gone = it.next();
            if (!onScreen(gone.x(), gone.y()) && !isWithThePlayer(gone.who())) {
                comeOut(gone);
                int index = gone.slots()[gone.index()] == null ? gone.index() : freeSlot(gone.slots());
                if (index >= 0) {
                    gone.slots()[index] = gone.who();
                }
                it.remove();
            }
        }
    }

    private void putRisenToRest() {
        EntityUseCase[] monsters = game.world().monsters[WORLD];
        risen.removeIf(zombie -> {
            if (onScreen(zombie)) {
                return false;
            }
            for (int i = 0; i < monsters.length; i++) {
                if (monsters[i] == zombie) {
                    monsters[i] = null;
                }
            }
            return true;
        });
    }

    private void riseZombies() {
        if (game.world().currentMap() != WORLD || --framesToRise > 0) {
            return;
        }
        framesToRise = RISE_EVERY_FRAMES;
        EntityUseCase[] monsters = game.world().monsters[WORLD];
        int slot = freeSlot(monsters);
        if (risen.size() >= MOST_RISEN || slot < 0) {
            return;
        }
        ZombieUseCase zombie = new ZombieUseCase(game);
        if (placeOutOfSight(zombie)) {
            monsters[slot] = zombie;
            risen.add(zombie);
        }
    }

    // A free tile around the player, just off the screen
    private boolean placeOutOfSight(EntityUseCase zombie) {
        int tile = game.dimensions().tileSize();
        int playerCol = game.player().worldX() / tile;
        int playerRow = game.player().worldY() / tile;
        for (int i = 0; i < RISE_TRIES; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            int tiles = NEAREST_RISE_TILES + random.nextInt(MORE_RISE_TILES);
            int col = playerCol + (int) Math.round(Math.cos(angle) * tiles);
            int row = playerRow + (int) Math.round(Math.sin(angle) * tiles);
            zombie.moveTo(col * tile, row * tile);
            if (isFree(col, row) && !onScreen(zombie)) {
                return true;
            }
        }
        return false;
    }

    private boolean isFree(int col, int row) {
        if (!game.tileMap().contains(WORLD, col, row) || game.tileMap().isSolid(WORLD, col, row)
                || RefugeUseCase.ANY.keepsAway(WORLD, new GridPoint(col, row))) {
            return false;
        }
        int tile = game.dimensions().tileSize();
        for (EntityUseCase breakable : game.world().interactiveTiles[WORLD]) {
            if (breakable != null && breakable.worldX() / tile == col && breakable.worldY() / tile == row) {
                return false;
            }
        }
        return true;
    }

    // On the world map and within the screen, with a tile to spare
    private boolean onScreen(EntityUseCase who) {
        return onScreen(who.worldX(), who.worldY());
    }

    private boolean onScreen(int x, int y) {
        if (game.world().currentMap() != WORLD) {
            return false;
        }
        int tile = game.dimensions().tileSize();
        int halfWidth = (game.dimensions().screen().columns() / 2 + 1) * tile;
        int halfHeight = (game.dimensions().screen().rows() / 2 + 1) * tile;
        return Math.abs(x - game.player().worldX()) <= halfWidth
                && Math.abs(y - game.player().worldY()) <= halfHeight;
    }

    private static int freeSlot(EntityUseCase[] slots) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) {
                return i;
            }
        }
        return -1;
    }
}
