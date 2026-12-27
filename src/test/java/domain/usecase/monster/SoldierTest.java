package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import org.junit.jupiter.api.Test;

/** A soldier fires bursts only while it sees the player in front of it; it stands still to aim. */
class SoldierTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();

    private Soldier soldierRightOfPlayer(int tiles, Direction facing) {
        Soldier soldier = new Soldier(game);
        soldier.worldX = player.worldX + tiles * TILE;
        soldier.worldY = player.worldY;
        soldier.direction = facing;
        game.world().monstersHere()[0] = soldier;
        return soldier;
    }

    private long bulletsFlying() {
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).filter(shot -> shot.alive).count();
    }

    private void frames(Entity entity, int count) {
        for (int i = 0; i < count; i++) {
            entity.update();
        }
    }

    @Test
    void facingThePlayerItStopsAndFires() {
        Soldier soldier = soldierRightOfPlayer(5, Direction.LEFT);
        int x = soldier.worldX;

        frames(soldier, 1);

        assertTrue(soldier.attacking, "the gun is raised");
        assertEquals(1, bulletsFlying());
        assertEquals(x, soldier.worldX, "it stands still to aim");
    }

    @Test
    void itFiresInBurstsAndThenRests() {
        Soldier soldier = soldierRightOfPlayer(3, Direction.LEFT);
        int burstTime = (Soldier.BURST - 1) * (Soldier.SHOT_FRAMES + 1) + 1;

        frames(soldier, burstTime);
        long afterBurst = shotsSoFar();
        frames(soldier, Soldier.REST_FRAMES / 2);

        assertEquals(Soldier.BURST, afterBurst);
        assertEquals(Soldier.BURST, shotsSoFar(), "it rests after a burst");
    }

    private long shotsSoFar() {
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).count();
    }

    @Test
    void withItsBackToThePlayerItDoesNotSeeThem() {
        Soldier soldier = soldierRightOfPlayer(5, Direction.RIGHT);

        frames(soldier, 1);

        assertFalse(soldier.attacking);
        assertEquals(0, bulletsFlying());
    }

    @Test
    void tooFarAwayItDoesNotSeeThem() {
        Soldier soldier = soldierRightOfPlayer(9, Direction.LEFT);

        frames(soldier, 1);

        assertEquals(0, bulletsFlying());
    }

    @Test
    void veryCloseItHearsThePlayerAndTurns() {
        Soldier soldier = soldierRightOfPlayer(1, Direction.RIGHT);

        frames(soldier, 1);

        assertEquals(Direction.LEFT, soldier.direction);
        assertTrue(soldier.attacking);
    }

    @Test
    void itsBulletsHurtThePlayer() {
        Soldier soldier = soldierRightOfPlayer(3, Direction.LEFT);
        int life = player.life().current();

        for (int i = 0; i < 20; i++) {
            soldier.update();
            for (Entity shot : game.world().projectilesHere()) {
                if (shot != null && shot.alive) {
                    shot.update();
                }
            }
        }

        assertTrue(player.life().current() < life);
    }
}
