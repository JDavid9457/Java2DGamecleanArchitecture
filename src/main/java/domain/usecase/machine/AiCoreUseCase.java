package domain.usecase.machine;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.EntityType;
import domain.model.errand.gateway.Errand;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.quest.AssessmentErrandUseCase;
import domain.usecase.quest.VegaStartUseCase;

/**
 * The artificial intelligence of the laboratory: a big machine that does nothing but blink while it is
 * switched off, and has a face once it is awake. Its screen still tells what it was.
 */
public class AiCoreUseCase extends EntityUseCase {

    /** How many tiles wide and high it is. */
    public static final int TILES = 3;

    private static final String SPRITES = "lab/ai_core_";
    private static final String AWAKE_SPRITES = "lab/ai_core_awake_";
    private static final Box SOLID_AREA = new Box(6, 52, 132, 88);
    // The row its foot stands on: who is above it is behind it
    private static final int FOOT_Y = 92;

    private final Errand assessment;
    private final VegaStartUseCase start;

    public AiCoreUseCase(Surroundings game) {
        super(game);
        assessment = new AssessmentErrandUseCase(game);
        start = new VegaStartUseCase(game);
        type = EntityType.NPC;
        name = GameText.VEGA;
        solidArea = SOLID_AREA;
        dialogues = GameText.VEGA_SCREEN::lines;
        usePictures(SPRITES);
    }

    private void usePictures(String name) {
        look().useFramesForAllDirections(new Sprite(name + 1, TILES, TILES), new Sprite(name + 2, TILES, TILES));
    }

    @Override
    public void setAction() {
        standStill = true;
        if (start.isAwake()) {
            usePictures(AWAKE_SPRITES);
        }
    }

    /** An engineer who comes to start it again reads what it needs, or talks to it; anybody else reads what it was. */
    @Override
    public void speak() {
        assessment.talk().or(start::talkToVega).ifPresentOrElse(events()::showDialogue, super::speak);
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
