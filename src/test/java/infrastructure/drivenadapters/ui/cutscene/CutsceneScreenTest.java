package infrastructure.drivenadapters.ui.cutscene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.cutscene.Shot;
import domain.model.cutscene.ShotId;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.cutscene.PlaneCrashUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;

/** Every shot of the opening scene is drawn from beginning to end with pictures that exist. */
class CutsceneScreenTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final CutsceneScreen screen = new CutsceneScreen(game, new SpriteRepository(48));

    @ParameterizedTest
    @EnumSource(ShotId.class)
    void itIsDrawnAtEveryMoment(ShotId id) {
        Shot shot = PlaneCrashUseCase.SHOTS.stream().filter(one -> one.id() == id).findFirst().orElseThrow();
        game.cutscene().play(List.of(shot), () -> { });
        BufferedImage picture = new BufferedImage(960, 576, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = picture.createGraphics();

        for (int frame = 0; frame < shot.frames(); frame += 10) {
            screen.draw(g2);
            for (int i = 0; i < 10; i++) {
                game.cutscene().tick();
            }
        }

        assertTrue(g2.getTransform().isIdentity(), "the camera is left as it was");
        assertEquals(0xFF000000, picture.getRGB(2, 570), "the bar under it is black");
    }
}
