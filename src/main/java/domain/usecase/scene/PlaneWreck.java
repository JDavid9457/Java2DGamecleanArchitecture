package domain.usecase.scene;

import domain.usecase.entity.EntityType;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.StoryText;

/** What is left of the player's plane, in its crater. It never moves; looking at it (Enter) says something. */
public class PlaneWreck extends Entity {

    /** How many tiles wide and high it is. */
    public static final int WIDTH = 5;
    public static final int HEIGHT = 3;

    private static final Sprite PICTURE = new Sprite("vehicle/plane_wreck", WIDTH, HEIGHT);
    private static final Box SOLID_AREA = new Box(20, 50, 200, 74);
    // Who is above this row is behind it
    private static final int FOOT_Y = 70;

    public PlaneWreck(Surroundings game) {
        super(game);
        type = EntityType.NPC;
        name = StoryText.WRECK;
        solidArea = SOLID_AREA;
        dialogues = StoryText.WRECK_DIALOGUES::lines;
        useFramesForAllDirections(PICTURE, PICTURE);
    }

    @Override
    public void setAction() {
        standStill = true;
    }

    @Override
    public boolean isObstacle() {
        return true;
    }

    @Override
    public boolean comesOutAtNight() {
        return true;
    }

    // A bottle or a stone does nothing to it
    @Override
    public void makeDizzy(int time) {
        // It is made of iron
    }

    @Override
    public int depth() {
        return worldY + FOOT_Y;
    }
}
