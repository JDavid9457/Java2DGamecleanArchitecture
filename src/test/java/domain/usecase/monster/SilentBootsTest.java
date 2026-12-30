package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.BootsUseCase;

/** With the silent boots on, whoever looks and listens notices the player from half as far. */
class SilentBootsTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final BootsUseCase bootsUseCase = new BootsUseCase(game.events());

    private boolean robotNotices(double tiles, Direction facing) {
        RobotUseCase robotUseCase = new RobotUseCase(game);
        robotUseCase.moveTo((int) (playerUseCase.worldX() + tiles * TILE), playerUseCase.worldY());
        robotUseCase.face(facing);
        robotUseCase.setAction();
        return robotUseCase.isOnGuard();
    }

    private boolean soldierFires(double tiles, boolean hurtBefore) {
        SoldierUseCase soldierUseCase = new SoldierUseCase(game);
        soldierUseCase.moveTo((int) (playerUseCase.worldX() + tiles * TILE), playerUseCase.worldY());
        soldierUseCase.face(Direction.LEFT);
        if (hurtBefore) {
            soldierUseCase.brain().hurt(soldierUseCase);
        }
        soldierUseCase.setAction();
        return soldierUseCase.isAttacking();
    }

    @Test
    void aRobotNoticesThemFromHalfAsFar() {
        assertTrue(robotNotices(5, Direction.LEFT));

        bootsUseCase.useFromInventory(playerUseCase);

        assertFalse(robotNotices(5, Direction.LEFT));
        assertTrue(robotNotices(2.5, Direction.LEFT));
    }

    @Test
    void rightBehindARobotTheyAreNotHeard() {
        assertTrue(robotNotices(1, Direction.RIGHT));

        bootsUseCase.useFromInventory(playerUseCase);

        assertFalse(robotNotices(1, Direction.RIGHT));
    }

    @Test
    void aSoldierAlreadyLookingForThemIsNotFooled() {
        assertTrue(soldierFires(6, false));

        bootsUseCase.useFromInventory(playerUseCase);

        assertFalse(soldierFires(6, false));
        assertTrue(soldierFires(6, true));
    }

    @Test
    void whoSmellsIsNotFooled() {
        bootsUseCase.useFromInventory(playerUseCase);

        assertEquals(6, EyesUseCase.ALL_ROUND.reach(new GreenSlimeUseCase(game), 6));
    }

    @Test
    void choosingThemAgainTakesThemOff() {
        bootsUseCase.useFromInventory(playerUseCase);
        bootsUseCase.useFromInventory(playerUseCase);

        assertTrue(robotNotices(5, Direction.LEFT));
    }
}
