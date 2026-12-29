package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.Boots;

/** With the silent boots on, whoever looks and listens notices the player from half as far. */
class SilentBootsTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Boots boots = new Boots(game.events());

    private boolean robotNotices(double tiles, Direction facing) {
        Robot robot = new Robot(game);
        robot.moveTo((int) (player.worldX() + tiles * TILE), player.worldY());
        robot.face(facing);
        robot.setAction();
        return robot.isOnGuard();
    }

    private boolean soldierFires(double tiles, boolean hurtBefore) {
        Soldier soldier = new Soldier(game);
        soldier.moveTo((int) (player.worldX() + tiles * TILE), player.worldY());
        soldier.face(Direction.LEFT);
        if (hurtBefore) {
            soldier.brain().hurt(soldier);
        }
        soldier.setAction();
        return soldier.isAttacking();
    }

    @Test
    void aRobotNoticesThemFromHalfAsFar() {
        assertTrue(robotNotices(5, Direction.LEFT));

        boots.useFromInventory(player);

        assertFalse(robotNotices(5, Direction.LEFT));
        assertTrue(robotNotices(2.5, Direction.LEFT));
    }

    @Test
    void rightBehindARobotTheyAreNotHeard() {
        assertTrue(robotNotices(1, Direction.RIGHT));

        boots.useFromInventory(player);

        assertFalse(robotNotices(1, Direction.RIGHT));
    }

    @Test
    void aSoldierAlreadyLookingForThemIsNotFooled() {
        assertTrue(soldierFires(6, false));

        boots.useFromInventory(player);

        assertFalse(soldierFires(6, false));
        assertTrue(soldierFires(6, true));
    }

    @Test
    void whoSmellsIsNotFooled() {
        boots.useFromInventory(player);

        assertEquals(6, Eyes.ALL_ROUND.reach(new GreenSlime(game), 6));
    }

    @Test
    void choosingThemAgainTakesThemOff() {
        boots.useFromInventory(player);
        boots.useFromInventory(player);

        assertTrue(robotNotices(5, Direction.LEFT));
    }
}
