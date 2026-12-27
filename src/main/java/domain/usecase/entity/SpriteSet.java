package domain.usecase.entity;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;

/**
 * The pictures of something seen from its four sides, two for each one so
 * that it can be animated. Only names; the presentation turns them into images.
 */
public final class SpriteSet {

    private record Pair(Sprite first, Sprite second) {
    }

    private final Map<Direction, Pair> pairs = new EnumMap<>(Direction.class);

    private SpriteSet() {
    }

    /**
     * One tile each: name_up_1, name_up_2 ... name_right_2.
     *
     * @param name base name of the images, not null
     * @return the eight pictures
     */
    public static SpriteSet walking(String name) {
        return swinging(name, 1);
    }

    /**
     * Longer than a tile in the direction it faces: up and down are taller,
     * left and right wider.
     *
     * @param name  base name of the images, not null
     * @param tiles how long, &gt;= 1
     * @return the eight pictures
     */
    public static SpriteSet swinging(String name, int tiles) {
        SpriteSet set = new SpriteSet();
        for (Direction way : Direction.values()) {
            boolean vertical = way == Direction.UP || way == Direction.DOWN;
            int width = vertical ? 1 : tiles;
            int height = vertical ? tiles : 1;
            String side = name + "_" + way.name().toLowerCase(Locale.ROOT);
            set.pairs.put(way, new Pair(new Sprite(side + "_1", width, height), new Sprite(side + "_2", width, height)));
        }
        return set;
    }

    /**
     * @param name  prefix of the pictures: name_down_1, name_down_2...
     * @param tiles how wide and how high they are, in tiles, &gt;= 1
     * @return a pair of square pictures for each direction
     */
    public static SpriteSet big(String name, int tiles) {
        SpriteSet set = new SpriteSet();
        for (Direction way : Direction.values()) {
            String side = name + "_" + way.name().toLowerCase(Locale.ROOT);
            set.pairs.put(way, new Pair(new Sprite(side + "_1", tiles, tiles), new Sprite(side + "_2", tiles, tiles)));
        }
        return set;
    }

    /**
     * The same two pictures whatever the direction.
     *
     * @param first  not null
     * @param second not null; the same as first for something that does not move
     * @return the set
     */
    public static SpriteSet same(Sprite first, Sprite second) {
        Pair pair = new Pair(Objects.requireNonNull(first, "first"), Objects.requireNonNull(second, "second"));
        SpriteSet set = new SpriteSet();
        for (Direction way : Direction.values()) {
            set.pairs.put(way, pair);
        }
        return set;
    }

    /**
     * @param way   where it faces, not null
     * @param first true for the first picture of the animation, false for the second
     * @return the picture
     */
    public Sprite frame(Direction way, boolean first) {
        Pair pair = pairs.get(Objects.requireNonNull(way, "way"));
        return first ? pair.first() : pair.second();
    }

    /** @return every picture of the set, for checking that they exist */
    public Collection<Sprite> all() {
        return pairs.values().stream().flatMap(pair -> List.of(pair.first(), pair.second()).stream()).toList();
    }
}
