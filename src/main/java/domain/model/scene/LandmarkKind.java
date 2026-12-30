package domain.model.scene;

import java.util.List;

import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.text.gateway.PhraseRepository;
import domain.model.text.StoryText;

/** The big things of the world that never move. */
public enum LandmarkKind {
    /** What is left of the player's plane, in its crater. */
    PLANE_WRECK(new Look(new Sprite("vehicle/plane_wreck", 5, 3), new Box(20, 50, 200, 74), 70), StoryText.WRECK,
            StoryText.WRECK_DIALOGUES),
    /** The four solar panels of the plane, set up in the camp of the soldiers. */
    SOLAR_ARRAY(new Look(new Sprite("objects/solar_array", 4, 2), new Box(8, 48, 176, 40), 60), StoryText.SOLAR_ARRAY,
            StoryText.SOLAR_ARRAY_DIALOGUES),
    /** A tent of the soldiers. */
    ARMY_TENT(new Look(new Sprite("objects/army_tent", 3, 3), new Box(12, 72, 120, 54), 100), StoryText.ARMY_TENT,
            StoryText.ARMY_TENT_DIALOGUES),
    /** The hangar of the army base, with half its roof gone. */
    BASE_HANGAR(new Look(new Sprite("objects/base_hangar", 5, 3), new Box(6, 78, 228, 60), 118), StoryText.BASE_HANGAR,
            StoryText.BASE_HANGAR_DIALOGUES),
    /** Its watchtower, about to fall. */
    BASE_TOWER(new Look(new Sprite("objects/base_tower", 2, 4), new Box(10, 142, 80, 44), 168), StoryText.BASE_TOWER,
            StoryText.BASE_TOWER_DIALOGUES),
    /** The helicopter that did not take off in time. */
    BASE_HELICOPTER(new Look(new Sprite("objects/base_helicopter", 4, 3), new Box(12, 82, 168, 50), 118),
            StoryText.BASE_HELICOPTER, StoryText.BASE_HELICOPTER_DIALOGUES),
    /** The hole left in the ground of the town, before the data center. */
    SINKHOLE(new Look(new Sprite("objects/sinkhole", 2, 2), new Box(12, 20, 72, 60), 0), StoryText.SINKHOLE,
            StoryText.SINKHOLE_DIALOGUES),
    /** What the hidden laboratory was for. */
    LAB_LOG(new Look(new Sprite("lab/leak_terminal", 1, 1), Look.WHOLE_TILE, 40), StoryText.LAB_LOG,
            StoryText.LAB_LOG_DIALOGUES),
    /** How the leak began. */
    LAB_DIARY(new Look(new Sprite("lab/leak_terminal", 1, 1), Look.WHOLE_TILE, 40), StoryText.LAB_DIARY,
            StoryText.LAB_DIARY_DIALOGUES),
    /** What locks and unlocks its way out. */
    LAB_CONSOLE(new Look(new Sprite("lab/leak_console", 1, 1), Look.WHOLE_TILE, 40), StoryText.LAB_CONSOLE,
            StoryText.LAB_CONSOLE_DIALOGUES),
    /** Its way out. */
    LAB_DOOR(new Look(new Sprite("lab/leak_door", 1, 1), Look.WHOLE_TILE, 40), StoryText.LAB_DOOR,
            StoryText.LAB_DOOR_DIALOGUES),
    /** Beside the data center: room for its four solar panels. */
    PANEL_RACK(new Look(new Sprite("objects/panel_rack", 4, 2), new Box(8, 48, 176, 40), 60), StoryText.PANEL_RACK,
            StoryText.PANEL_RACK_DIALOGUES),
    /** The one of the laboratory, always on. */
    COFFEE_MACHINE(new Look(new Sprite("lab/coffee_machine", 1, 1), Look.WHOLE_TILE, 40), StoryText.COFFEE_MACHINE,
            StoryText.COFFEE_MACHINE_DIALOGUES);

    /**
     * @param picture   its picture, not null
     * @param solidArea the part nobody walks through, in pixels from its corner, not null
     * @param footY     whoever is above this row of pixels is behind it
     */
    public record Look(Sprite picture, Box solidArea, int footY) {
        private static final Box WHOLE_TILE = new Box(1, 1, 46, 46);
    }

    private static final String AFTER = "_after";

    private final Look look;
    private final StoryText title;
    private final StoryText words;

    LandmarkKind(Look look, StoryText title, StoryText words) {
        this.look = look;
        this.title = title;
        this.words = words;
    }

    public Look look() {
        return look;
    }

    // Its picture once it has changed
    public Sprite after() {
        return new Sprite(look.picture().name() + AFTER, look.picture().width(), look.picture().height());
    }

    public PhraseRepository title() {
        return title;
    }

    public List<String> words() {
        return words.lines();
    }
}
