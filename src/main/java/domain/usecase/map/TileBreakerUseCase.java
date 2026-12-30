package domain.usecase.map;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import domain.model.map.TileSpot;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;
import domain.usecase.map.BreakableTilesUseCase.Breakable;

/**
 * Trees cut down and rocks broken with tools. Counts the hits each tile has
 * taken (one per swing of the tool), changes the tile when it breaks, and
 * remembers every broken tile so that saved games keep them broken.
 */
public class TileBreakerUseCase implements Saveable {

    /** What one hit did. */
    public enum Result {
        /** Nothing: this swing had already hit that tile. */
        NOTHING,
        /** The tile took the hit but still stands. */
        HIT,
        /** The tile broke and was replaced. */
        BROKEN
    }

    private static final String KEY = "brokenTiles";
    private static final String TILES = "tiles";
    private static final String SEPARATOR = ",";

    private record Damage(int hits, int swing) {
    }

    private final TileMapUseCase tileMapUseCase;
    private final Runnable reloadMaps;
    private final Map<TileSpot, Damage> damage = new HashMap<>();
    // Broken tiles in the order they broke, with the tile each one became
    private final Map<TileSpot, Integer> broken = new LinkedHashMap<>();

    /**
     * @param tileMapUseCase the maps whose tiles are broken, not null
     * @param reloadMaps     reads every map file again (the original layout), not null
     * @throws NullPointerException if an argument is null
     */
    public TileBreakerUseCase(TileMapUseCase tileMapUseCase, Runnable reloadMaps) {
        this.tileMapUseCase = Objects.requireNonNull(tileMapUseCase, "tileMap");
        this.reloadMaps = Objects.requireNonNull(reloadMaps, "reloadMaps");
    }

    /**
     * Hits a tile once. A swing counts only once on the same tile, however
     * many frames the tool touches it.
     *
     * @param spot  the tile, not null
     * @param what  how it breaks, not null
     * @param power hits this tool counts as, &gt;= 1
     * @param swing number of the swing (each swing of the player has a new one)
     * @return what happened
     * @throws IllegalArgumentException if power is less than 1
     */
    public Result hit(TileSpot spot, Breakable what, int power, int swing) {
        Objects.requireNonNull(spot, "spot");
        Objects.requireNonNull(what, "what");
        if (power < 1) {
            throw new IllegalArgumentException("power must be >= 1 but was " + power);
        }
        Damage before = damage.getOrDefault(spot, new Damage(0, swing - 1));
        if (before.swing() == swing) {
            return Result.NOTHING;
        }
        int hits = before.hits() + power;
        if (hits < what.hits()) {
            damage.put(spot, new Damage(hits, swing));
            return Result.HIT;
        }
        damage.remove(spot);
        breakTile(spot, what.becomes());
        return Result.BROKEN;
    }

    /** @return how many hits that tile has taken so far */
    public int hitsOn(TileSpot spot) {
        Damage taken = damage.get(spot);
        return taken == null ? 0 : taken.hits();
    }

    /** Every tree and rock grows back: the maps are read again and nothing is broken. */
    public void reset() {
        damage.clear();
        broken.clear();
        reloadMaps.run();
    }

    private void breakTile(TileSpot spot, int becomes) {
        tileMapUseCase.setTile(spot.map(), spot.col(), spot.row(), becomes);
        broken.put(spot, becomes);
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        List<String> lines = new ArrayList<>();
        broken.forEach((spot, tile) -> lines.add(String.join(SEPARATOR, String.valueOf(spot.map()),
                String.valueOf(spot.col()), String.valueOf(spot.row()), String.valueOf(tile))));
        out.putStrings(TILES, lines);
    }

    // The maps go back to their files, then the saved broken tiles are broken again
    @Override
    public void readFrom(SaveSection in) {
        reset();
        for (String line : in.getStrings(TILES)) {
            restore(line);
        }
    }

    // A damaged or out-of-date line is skipped: the tile simply stands
    private void restore(String line) {
        String[] parts = line.split(SEPARATOR);
        if (parts.length != 4) {
            return;
        }
        try {
            TileSpot spot = new TileSpot(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer
                    .parseInt(parts[2]));
            // What stands there now may not be what was broken: the world has grown since
            if (tileMapUseCase.contains(spot.map(), spot.col(), spot.row())
                    && BreakableTilesUseCase.of(tileMapUseCase.tileAt(spot.map(), spot.col(), spot.row()))
                    .isPresent()) {
                breakTile(spot, Integer.parseInt(parts[3]));
            }
        } catch (IllegalArgumentException e) {
            // not a number, or a negative one
        }
    }
}
