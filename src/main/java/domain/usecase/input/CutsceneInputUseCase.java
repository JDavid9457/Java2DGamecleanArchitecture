package domain.usecase.input;

import java.util.Objects;

import domain.model.game.GameAction;
import domain.usecase.cutscene.CutscenePlayerUseCase;

/** A scene is being played: Enter goes on to the next shot, Escape skips it whole. */
public class CutsceneInputUseCase extends StateInputUseCase {

    private final CutscenePlayerUseCase scene;

    public CutsceneInputUseCase(MenuDeskUseCase desk, CutscenePlayerUseCase scene) {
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
