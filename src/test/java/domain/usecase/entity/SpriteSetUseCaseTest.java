package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;

/** The pictures of whoever walks, step by step. */
class SpriteSetUseCaseTest {

    @Test
    void afterTheLastStepComesTheFirstOne() {
        SpriteSetUseCase walk = SpriteSetUseCase.striding("someone", 8);

        assertEquals("someone_left_1", walk.frame(Direction.LEFT, true).name());
        assertEquals("someone_left_2", walk.step(Direction.LEFT, 0).name());
        assertEquals("someone_left_9", walk.step(Direction.LEFT, 7).name());
        assertEquals("someone_left_2", walk.step(Direction.LEFT, 8).name());
        assertEquals(36, walk.all().size());
    }

    @Test
    void thePlayerTakesStepsAndStandsStillWhenTheyStop() {
        GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
        PlayerUseCase playerUseCase = game.player();
        FakePorts.Input keys = (FakePorts.Input) game.input();
        playerUseCase.face(Direction.DOWN);
        String still = playerUseCase.standingFrame().name();
        assertEquals(still, playerUseCase.walkFrame().name());

        keys.held.add(GameAction.DOWN);
        playerUseCase.update();
        String first = playerUseCase.walkFrame().name();
        for (int i = 0; i < 8; i++) {
            playerUseCase.update();
        }
        String later = playerUseCase.walkFrame().name();
        keys.held.clear();
        playerUseCase.update();

        assertNotEquals(still, first);
        assertNotEquals(first, later);
        assertEquals(still, playerUseCase.walkFrame().name());
    }
}
