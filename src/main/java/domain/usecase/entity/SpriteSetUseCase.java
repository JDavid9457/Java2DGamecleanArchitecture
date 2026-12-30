package domain.usecase.entity;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.IntStream;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;

/**
 * The pictures of something seen from its four sides, two or more for each one
 * so that it can be animated. Only names; the presentation turns them into images.
 */
public final class SpriteSetUseCase {

    private static final int PAIR = 2;

    // For each side: the first is also how it looks standing still
    private final Map<Direction, List<Sprite>> pictures = new EnumMap<>(Direction.class);

    private SpriteSetUseCase(Function<Direction, List<Sprite>> picturesOf) {
        for (Direction way : Direction.values()) {
            pictures.put(way, picturesOf.apply(way));
        }
    }

    /**
     * One tile each: name_up_1, name_up_2 ... name_right_2.
     *
     * @param name base name of the images, not null
     * @return the eight pictures
     */
    public static SpriteSetUseCase walking(String name) {
        return swinging(name, 1);
    }

    /**
     * One tile each: name_up_1 standing still, and from name_up_2 on a whole
     * cycle of steps; the same for the other sides.
     *
     * @param name  base name of the images, not null
     * @param steps how many pictures the cycle has, &gt;= 1
     * @return the pictures, for {@link #step(Direction, int)}
     */
    public static SpriteSetUseCase striding(String name, int steps) {
        return new SpriteSetUseCase(way -> numbered(way, steps + 1, new Sprite(name, 1, 1)));
    }

    /**
     * Like {@link #striding(String, int)}, for something several tiles wide and high that rolls.
     *
     * @param name  base name of the images, not null
     * @param tiles how wide and how high they are, in tiles, &gt;= 1
     * @param steps how many pictures its wheels take to go round, &gt;= 1
     * @return the pictures, for {@link #step(Direction, int)}
     */
    public static SpriteSetUseCase rolling(String name, int tiles, int steps) {
        return new SpriteSetUseCase(way -> numbered(way, steps + 1, new Sprite(name, tiles, tiles)));
    }

    /**
     * Longer than a tile in the direction it faces: up and down are taller,
     * left and right wider.
     *
     * @param name  base name of the images, not null
     * @param tiles how long, &gt;= 1
     * @return the eight pictures
     */
    public static SpriteSetUseCase swinging(String name, int tiles) {
        return new SpriteSetUseCase(way -> {
            boolean vertical = way == Direction.UP || way == Direction.DOWN;
            return numbered(way, PAIR, new Sprite(name, vertical ? 1 : tiles, vertical ? tiles : 1));
        });
    }

    /**
     * @param name  prefix of the pictures: name_down_1, name_down_2...
     * @param tiles how wide and how high they are, in tiles, &gt;= 1
     * @return a pair of square pictures for each direction
     */
    public static SpriteSetUseCase big(String name, int tiles) {
        return new SpriteSetUseCase(way -> numbered(way, PAIR, new Sprite(name, tiles, tiles)));
    }

    // name_way_1 .. name_way_count, with the name and the size of the model
    private static List<Sprite> numbered(Direction way, int count, Sprite model) {
        String side = model.name() + "_" + way.name().toLowerCase(Locale.ROOT) + "_";
        return IntStream.rangeClosed(1, count)
                .mapToObj(number -> new Sprite(side + number, model.width(), model.height())).toList();
    }

    /**
     * The same two pictures whatever the direction.
     *
     * @param first  not null
     * @param second not null; the same as first for something that does not move
     * @return the set
     */
    public static SpriteSetUseCase same(Sprite first, Sprite second) {
        List<Sprite> pair = List.of(first, second);
        return new SpriteSetUseCase(way -> pair);
    }

    /**
     * @param way   where it faces, not null
     * @param first true for the first picture of the animation, false for the second
     * @return the picture
     */
    public Sprite frame(Direction way, boolean first) {
        return pictures.get(Objects.requireNonNull(way, "way")).get(first ? 0 : 1);
    }

    /**
     * @param way    where it faces, not null
     * @param number which step, &gt;= 0: after the last one of the cycle comes the first again
     * @return the picture of that step
     */
    public Sprite step(Direction way, int number) {
        List<Sprite> side = pictures.get(Objects.requireNonNull(way, "way"));
        return side.get(1 + number % (side.size() - 1));
    }

    /** @return how many pictures its cycle of steps has */
    public int steps() {
        return pictures.get(Direction.DOWN).size() - 1;
    }

    /** @return true if it has a whole cycle of steps, and not only a pair of pictures that alternate */
    public boolean isStride() {
        return steps() >= PAIR;
    }

    /** @return every picture of the set, for checking that they exist */
    public Collection<Sprite> all() {
        return pictures.values().stream().flatMap(List::stream).toList();
    }
}
