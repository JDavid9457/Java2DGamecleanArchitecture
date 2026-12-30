package domain.model.map;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import domain.model.pathfinding.GridPoint;

/**
 * The roads of the world: straight stretches between crossings, always along
 * a row or a column. They go round the village and the fenced town, never through them.
 */
public final class Roads {

    private record Stretch(GridPoint one, GridPoint other) {

        private Stream<GridPoint> from(GridPoint end) {
            if (one.equals(end)) {
                return Stream.of(other);
            }
            return other.equals(end) ? Stream.of(one) : Stream.empty();
        }
    }

    private static final GridPoint RUINS = new GridPoint(27, 17);
    private static final GridPoint POND = new GridPoint(44, 17);
    private static final GridPoint POND_BEND = new GridPoint(44, 21);
    private static final GridPoint NORTH = new GridPoint(50, 21);
    private static final GridPoint FOREST = new GridPoint(50, 34);
    private static final GridPoint NORTHEAST = new GridPoint(100, 21);
    private static final GridPoint WOODS_GATE = new GridPoint(103, 21);
    private static final GridPoint DESERT_CROSSING = new GridPoint(100, 55);
    private static final GridPoint DESERT = new GridPoint(90, 55);
    private static final GridPoint QUARRY_CROSSING = new GridPoint(100, 75);
    private static final GridPoint QUARRY = new GridPoint(112, 75);
    private static final GridPoint BASE_CROSSING = new GridPoint(100, 82);
    private static final GridPoint BASE = new GridPoint(93, 82);
    private static final GridPoint SOUTHEAST = new GridPoint(100, 101);
    private static final GridPoint FACTORY_CROSSING = new GridPoint(125, 101);
    private static final GridPoint FACTORY = new GridPoint(125, 107);
    private static final GridPoint EAST_END = new GridPoint(138, 101);
    private static final GridPoint SWAMP_CROSSING = new GridPoint(87, 101);
    private static final GridPoint SWAMP = new GridPoint(87, 105);
    private static final GridPoint SOUTH = new GridPoint(50, 101);
    private static final GridPoint SOUTH_CLEARING = new GridPoint(50, 88);
    private static final GridPoint FARM_CROSSING = new GridPoint(39, 101);
    private static final GridPoint FARM = new GridPoint(39, 107);
    private static final GridPoint WEST_END = new GridPoint(16, 101);

    private static final List<Stretch> STRETCHES = List.of(
            new Stretch(RUINS, POND), new Stretch(POND, POND_BEND), new Stretch(POND_BEND, NORTH),
            new Stretch(NORTH, FOREST), new Stretch(NORTH, NORTHEAST), new Stretch(NORTHEAST, WOODS_GATE),
            new Stretch(NORTHEAST, DESERT_CROSSING), new Stretch(DESERT_CROSSING, DESERT),
            new Stretch(DESERT_CROSSING, QUARRY_CROSSING), new Stretch(QUARRY_CROSSING, QUARRY),
            new Stretch(QUARRY_CROSSING, BASE_CROSSING), new Stretch(BASE_CROSSING, BASE),
            new Stretch(BASE_CROSSING, SOUTHEAST), new Stretch(SOUTHEAST, FACTORY_CROSSING),
            new Stretch(FACTORY_CROSSING, FACTORY), new Stretch(FACTORY_CROSSING, EAST_END),
            new Stretch(SOUTHEAST, SWAMP_CROSSING), new Stretch(SWAMP_CROSSING, SWAMP),
            new Stretch(SWAMP_CROSSING, SOUTH), new Stretch(SOUTH, SOUTH_CLEARING),
            new Stretch(SOUTH, FARM_CROSSING), new Stretch(FARM_CROSSING, FARM),
            new Stretch(FARM_CROSSING, WEST_END));

    private Roads() {
    }

    /** @return every crossing and every end, without repeating any; unmodifiable */
    public static List<GridPoint> crossings() {
        return STRETCHES.stream().flatMap(stretch -> Stream.of(stretch.one(), stretch.other())).distinct().toList();
    }

    /**
     * @param place a tile of the world, not null
     * @return the crossing that is closest to it as the crow flies
     */
    public static GridPoint nearestCrossing(GridPoint place) {
        return crossings().stream().min(Comparator.comparingDouble(crossing -> Math.hypot(
                crossing.col() - (double) place.col(), crossing.row() - (double) place.row()))).orElseThrow();
    }

    /**
     * @param crossing one of {@link #crossings()}, not null
     * @return the crossings a road leads to from there, in a straight line; empty if it is not a crossing
     */
    public static List<GridPoint> from(GridPoint crossing) {
        return STRETCHES.stream().flatMap(stretch -> stretch.from(crossing)).toList();
    }
}
