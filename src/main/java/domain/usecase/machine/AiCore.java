package domain.usecase.machine;

import domain.model.errand.Errand;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.usecase.entity.Entity;
import domain.usecase.entity.EntityType;
import domain.usecase.entity.Surroundings;
import domain.usecase.quest.AssessmentErrand;
import domain.usecase.text.GameText;

/**
 * The artificial intelligence of the laboratory, switched off: a big machine
 * that does nothing but blink. Its screen still tells what it was.
 */
public class AiCore extends Entity {

    /** How many tiles wide and high it is. */
    public static final int TILES = 3;

    private static final String SPRITES = "lab/ai_core_";
    private static final Box SOLID_AREA = new Box(6, 52, 132, 88);
    // The row its foot stands on: who is above it is behind it
    private static final int FOOT_Y = 92;

    private final Errand assessment;

    public AiCore(Surroundings game) {
        super(game);
        assessment = new AssessmentErrand(game);
        type = EntityType.NPC;
        name = GameText.VEGA;
        solidArea = SOLID_AREA;
        dialogues = GameText.VEGA_SCREEN::lines;
        useFramesForAllDirections(new Sprite(SPRITES + 1, TILES, TILES), new Sprite(SPRITES + 2, TILES, TILES));
    }

    @Override
    public void setAction() {
        standStill = true;
    }

    /** An engineer who comes to start it again reads what it needs; anybody else, what it was. */
    @Override
    public void speak() {
        assessment.talk().ifPresentOrElse(events()::showDialogue, super::speak);
    }

    @Override
    public boolean isObstacle() {
        return true;
    }

    @Override
    public boolean comesOutAtNight() {
        return true;
    }

    @Override
    public int depth() {
        return worldY + FOOT_Y;
    }
}
