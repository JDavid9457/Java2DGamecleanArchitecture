package infrastructure.drivenadapters.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The tiles of the game, as numbered in the map files. Changing a number here
 * changes the meaning of every map, so the table only grows.
 */
public final class TileCatalog {

    private static final boolean SOLID = true;
    private static final boolean WALKABLE = false;
    // Series of images: water00, water01 ...
    private static final String NUMBERED_IMAGE = "%s%02d";

    // 0..10 are all grass, so that the tile numbers in the map files have two digits
    private static final int LAST_PLACEHOLDER = 10;
    private static final String PLACEHOLDER_IMAGE = "grass00";
    // water00..water13 are tiles 12..25, road00..road12 are tiles 26..38
    private static final int FIRST_WATER = 12;
    private static final int WATER_IMAGES = 14;
    private static final String WATER = "water";
    private static final int FIRST_ROAD = 26;
    private static final int ROAD_IMAGES = 13;
    private static final String ROAD = "road";

    /**
     * A building, numbered by rows. Nobody walks through it but by its door, in the middle of the last row.
     *
     * @param first  the number of its first tile
     * @param images how its images are named, with their number
     * @param count  how many tiles it has
     * @param door   which of them is the door
     */
    private record Building(int first, String images, int count, int door) {

        private static Building small(int first, String name) {
            return new Building(first, name + "%d", 9, 7);
        }

        private static Building big(int first, String name) {
            return new Building(first, name + "%02d", 15, 12);
        }
    }

    // 3x3 tiles the small ones, 5x3 the big ones
    private static final List<Building> BUILDINGS = List.of(Building.small(48, "house_red_"),
            Building.small(57, "house_blue_"), Building.small(66, "house_green_"), Building.big(122, "lab_"),
            Building.small(150, "house_diner_"), Building.big(159, "hospital_"),
            Building.small(199, "house_armory_"));

    private static final List<TileDefinition> SINGLE_TILES = List.of(
            new TileDefinition(11, "grass01", WALKABLE),
            new TileDefinition(39, "earth", WALKABLE),
            new TileDefinition(40, "wall", SOLID),
            new TileDefinition(41, "tree", SOLID),
            new TileDefinition(42, "hut", WALKABLE),
            new TileDefinition(43, "floor01", WALKABLE),
            new TileDefinition(44, "table01", SOLID),
            new TileDefinition(45, "rock_grass", SOLID),
            new TileDefinition(46, "rock_sand", SOLID),
            new TileDefinition(47, "stump", WALKABLE),
            new TileDefinition(75, "mat", WALKABLE),
            new TileDefinition(76, "rug", WALKABLE),
            new TileDefinition(77, "plaster", SOLID),
            new TileDefinition(78, "bed_top", SOLID),
            new TileDefinition(79, "bed_bottom", SOLID),
            new TileDefinition(80, "bookshelf", SOLID),
            new TileDefinition(81, "stove", SOLID),
            new TileDefinition(82, "workbench", SOLID),
            new TileDefinition(83, "flowers", WALKABLE),
            new TileDefinition(84, "fence", SOLID),
            new TileDefinition(85, "well", SOLID),
            new TileDefinition(86, "cave_floor", WALKABLE),
            new TileDefinition(87, "cave_wall", SOLID),
            new TileDefinition(88, "cave_face", SOLID),
            new TileDefinition(89, "cave_rails", WALKABLE),
            new TileDefinition(90, "cave_beam", SOLID),
            new TileDefinition(91, "cave_lantern", SOLID),
            new TileDefinition(92, "cave_cart", SOLID),
            new TileDefinition(93, "mine_0", SOLID),
            new TileDefinition(94, "mine_1", SOLID),
            new TileDefinition(95, "mine_2", SOLID),
            new TileDefinition(96, "mine_3", SOLID),
            new TileDefinition(97, "mine_4", WALKABLE),
            new TileDefinition(98, "mine_5", SOLID),
            new TileDefinition(99, "cave_pebbles", WALKABLE),
            new TileDefinition(100, "rail_h", SOLID),
            new TileDefinition(101, "rail_v", SOLID),
            new TileDefinition(102, "rail_tl", SOLID),
            new TileDefinition(103, "rail_tr", SOLID),
            new TileDefinition(104, "rail_bl", SOLID),
            new TileDefinition(105, "rail_br", SOLID),
            new TileDefinition(106, "gate_top", SOLID),
            new TileDefinition(107, "gate_bottom", SOLID),
            new TileDefinition(108, "fence_side", SOLID),
            new TileDefinition(109, "hay", SOLID),
            new TileDefinition(110, "lab_floor", WALKABLE),
            new TileDefinition(111, "server_floor", WALKABLE),
            new TileDefinition(112, "lab_cables", WALKABLE),
            new TileDefinition(113, "lab_mat", WALKABLE),
            new TileDefinition(114, "lab_wall", SOLID),
            new TileDefinition(115, "lab_glass", SOLID),
            new TileDefinition(116, "lab_bench", SOLID),
            new TileDefinition(117, "lab_tank", SOLID),
            new TileDefinition(118, "lab_console", SOLID),
            new TileDefinition(119, "lab_shelf", SOLID),
            new TileDefinition(120, "server_rack", SOLID),
            new TileDefinition(121, "lab_plant", SOLID),
            new TileDefinition(137, "leak_floor", WALKABLE),
            new TileDefinition(138, "leak_blood", WALKABLE),
            new TileDefinition(139, "leak_crack", WALKABLE),
            new TileDefinition(140, "leak_wall", SOLID),
            new TileDefinition(141, "leak_wall_hand", SOLID),
            new TileDefinition(142, "leak_lamp", SOLID),
            new TileDefinition(143, "leak_tank_broken", SOLID),
            new TileDefinition(144, "leak_tank_full", SOLID),
            new TileDefinition(145, "leak_bench", SOLID),
            new TileDefinition(146, "leak_shelf", SOLID),
            new TileDefinition(147, "leak_rubble", SOLID),
            new TileDefinition(148, "leak_bed", SOLID),
            new TileDefinition(149, "manhole", WALKABLE),
            new TileDefinition(174, "diner_floor", WALKABLE),
            new TileDefinition(175, "diner_wall", SOLID),
            new TileDefinition(176, "diner_counter", SOLID),
            new TileDefinition(177, "diner_table", SOLID),
            new TileDefinition(178, "diner_stove", SOLID),
            new TileDefinition(179, "terrace_table", SOLID),
            new TileDefinition(180, "hospital_floor", WALKABLE),
            new TileDefinition(181, "hospital_wall", SOLID),
            new TileDefinition(182, "hospital_bed_top", SOLID),
            new TileDefinition(183, "hospital_bed_bottom", SOLID),
            new TileDefinition(184, "hospital_curtain", SOLID),
            new TileDefinition(185, "hospital_cabinet", SOLID),
            new TileDefinition(186, "hospital_mat", WALKABLE),
            new TileDefinition(187, "hospital_monitor", SOLID),
            new TileDefinition(188, "base_floor", WALKABLE),
            new TileDefinition(189, "base_floor_cracked", WALKABLE),
            new TileDefinition(190, "base_crater", WALKABLE),
            new TileDefinition(191, "base_wall", SOLID),
            new TileDefinition(192, "base_wall_broken", SOLID),
            new TileDefinition(193, "base_sandbags", SOLID),
            new TileDefinition(194, "base_wire", SOLID),
            new TileDefinition(195, "base_rubble", SOLID),
            new TileDefinition(196, "base_crates", SOLID),
            new TileDefinition(197, "hospital_floor_dirty", WALKABLE),
            new TileDefinition(198, "base_grate", WALKABLE),
            new TileDefinition(208, "armory_wall", SOLID),
            new TileDefinition(209, "armory_rack", SOLID),
            new TileDefinition(210, "armory_pistols", SOLID),
            new TileDefinition(211, "armory_counter", SOLID),
            new TileDefinition(212, "armory_target", SOLID));

    private static final List<TileDefinition> DEFINITIONS = build();

    private TileCatalog() {
    }

    /** @return every tile of the game, ordered by number, without repeated numbers; unmodifiable */
    public static List<TileDefinition> definitions() {
        return DEFINITIONS;
    }

    private static List<TileDefinition> build() {
        List<TileDefinition> tiles = new ArrayList<>();
        for (int i = 0; i <= LAST_PLACEHOLDER; i++) {
            tiles.add(new TileDefinition(i, PLACEHOLDER_IMAGE, WALKABLE));
        }
        addSeries(tiles, new Series(FIRST_WATER, WATER, WATER_IMAGES, Ground.WATER));
        addSeries(tiles, new Series(FIRST_ROAD, ROAD, ROAD_IMAGES, Ground.WALKABLE));
        BUILDINGS.forEach(building -> addBuilding(tiles, building));
        tiles.addAll(SINGLE_TILES);
        tiles.sort(Comparator.comparingInt(TileDefinition::number));
        return List.copyOf(tiles);
    }

    private static void addBuilding(List<TileDefinition> tiles, Building building) {
        for (int part = 0; part < building.count(); part++) {
            tiles.add(new TileDefinition(building.first() + part, building.images().formatted(part),
                    part != building.door()));
        }
    }

    private record Series(int firstNumber, String prefix, int count, Ground ground) {
    }

    /** What a series of tiles is like to walk on: water blocks, but the player can swim in it. */
    private enum Ground {
        WATER(SOLID, true),
        WALKABLE(TileCatalog.WALKABLE, false);

        private final boolean solid;
        private final boolean water;

        Ground(boolean solid, boolean water) {
            this.solid = solid;
            this.water = water;
        }
    }

    /** Tiles whose images are named prefix00, prefix01, ... and get consecutive numbers from firstNumber. */
    private static void addSeries(List<TileDefinition> tiles, Series series) {
        for (int n = 0; n < series.count(); n++) {
            tiles.add(new TileDefinition(series.firstNumber() + n, NUMBERED_IMAGE.formatted(series.prefix(), n),
                    series.ground().solid, series.ground().water));
        }
    }
}
