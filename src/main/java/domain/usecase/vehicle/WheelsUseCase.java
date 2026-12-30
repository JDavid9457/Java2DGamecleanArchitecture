package domain.usecase.vehicle;

import java.util.List;
import java.util.stream.IntStream;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.usecase.entity.SpriteSetUseCase;

/**
 * How a vehicle looks while it is driven: its wheels go round as far as it
 * moves, and on a bend it turns little by little, passing through the
 * pictures in between.
 */
final class WheelsUseCase {

    // The ways it can point, clockwise: the odd ones are only passed through
    private static final List<String> WAYS = List.of("up", "up_right", "right", "down_right", "down", "down_left",
            "left", "up_left");
    private static final List<Direction> STRAIGHT = List.of(Direction.UP, Direction.RIGHT, Direction.DOWN,
            Direction.LEFT);
    private static final int HALF_TURN = WAYS.size() / 2;
    private static final int FRAMES_PER_TURN = 4;
    private static final int PIXELS_PER_PICTURE = 7;

    private final SpriteSetUseCase pictures;
    private final List<Sprite> between;
    private int heading;
    private int framesToTurn;
    private int rolled;
    private boolean rolling;

    /**
     * @param name     base name of its pictures: name_down_1 standing still, name_down_2... rolling, name_down_right...
     * @param tiles    how wide and high they are
     * @param pictures how many its wheels take to go round
     */
    WheelsUseCase(String name, int tiles, int pictures) {
        this.pictures = SpriteSetUseCase.rolling(name, tiles, pictures);
        this.between = IntStream.range(0, WAYS.size() / 2)
                .mapToObj(i -> new Sprite(name + "_" + WAYS.get(2 * i + 1), tiles, tiles)).toList();
    }

    /** It points that way at once. */
    void point(Direction way) {
        heading = headingOf(way);
        rolling = false;
    }

    /**
     * One frame at the wheel.
     *
     * @param way  where it goes, not null
     * @param pace pixels it has moved, &gt;= 0
     */
    void roll(Direction way, int pace) {
        rolling = pace > 0;
        rolled += pace;
        int turn = Math.floorMod(headingOf(way) - heading, WAYS.size());
        if (turn == 0) {
            framesToTurn = 0;
        } else if (--framesToTurn <= 0) {
            framesToTurn = FRAMES_PER_TURN;
            heading = Math.floorMod(heading + (turn <= HALF_TURN ? 1 : -1), WAYS.size());
        }
    }

    /** @return how it looks now */
    Sprite picture() {
        if (heading % 2 != 0) {
            return between.get(heading / 2);
        }
        Direction way = STRAIGHT.get(heading / 2);
        return rolling ? pictures.step(way, rolled / PIXELS_PER_PICTURE) : pictures.frame(way, true);
    }

    /** @return every picture it may show, for checking that they exist */
    List<Sprite> all() {
        return IntStream.range(0, 2).boxed()
                .flatMap(part -> part == 0 ? pictures.all().stream() : between.stream()).toList();
    }

    private static int headingOf(Direction way) {
        return 2 * STRAIGHT.indexOf(way);
    }
}
