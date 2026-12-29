package domain.usecase.input;

import java.util.Objects;

import domain.model.game.GameAction;
import domain.usecase.cutscene.CutscenePlayer;

/** A scene is being played: Enter goes on to the next shot, Escape skips it whole. */
public class CutsceneInput extends StateInput {

    private final CutscenePlayer scene;

    public CutsceneInput(MenuDesk desk, CutscenePlayer scene) {
        super(desk);
        this.scene = Objects.requireNonNull(scene, "scene");
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.CONFIRM) {
            scene.nextShot();
        } else if (action == GameAction.MENU) {
            scene.skip();
        }
    }
}
