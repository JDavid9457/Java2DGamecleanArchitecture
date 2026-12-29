package domain.usecase.scene;

import java.util.List;

import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.text.Phrase;
import domain.usecase.text.StoryText;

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
            StoryText.ARMY_TENT_DIALOGUES);

    /**
     * @param picture   its picture, not null
     * @param solidArea the part nobody walks through, in pixels from its corner, not null
     * @param footY     whoever is above this row of pixels is behind it
     */
    record Look(Sprite picture, Box solidArea, int footY) {
    }

    private final Look look;
    private final StoryText title;
    private final StoryText words;

    LandmarkKind(Look look, StoryText title, StoryText words) {
        this.look = look;
        this.title = title;
        this.words = words;
    }

    Look look() {
        return look;
    }

    Phrase title() {
        return title;
    }

    List<String> words() {
        return words.lines();
    }
}
