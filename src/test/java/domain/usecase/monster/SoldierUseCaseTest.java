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
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import org.junit.jupiter.api.Test;

/** A soldier fires bursts only while it sees the player in front of it; it stands still to aim. */
class SoldierUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    private SoldierUseCase soldierRightOfPlayer(int tiles, Direction facing) {
        SoldierUseCase soldierUseCase = new SoldierUseCase(game);
        soldierUseCase.moveTo(playerUseCase.worldX() + tiles * TILE, playerUseCase.worldY());
        soldierUseCase.face(facing);
        game.world().monstersHere()[0] = soldierUseCase;
        return soldierUseCase;
    }

    private long bulletsFlying() {
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).filter(shot -> shot.isAlive())
                .count();
    }

    private void frames(EntityUseCase entityUseCase, int count) {
        for (int i = 0; i < count; i++) {
            entityUseCase.update();
        }
    }

    @Test
    void facingThePlayerItStopsAndFires() {
        SoldierUseCase soldierUseCase = soldierRightOfPlayer(5, Direction.LEFT);
        int x = soldierUseCase.worldX();

        frames(soldierUseCase, 1);

        assertTrue(soldierUseCase.isAttacking(), "the gun is raised");
        assertEquals(1, bulletsFlying());
        assertEquals(x, soldierUseCase.worldX(), "it stands still to aim");
    }

    @Test
    void itFiresInBurstsAndThenRests() {
        SoldierUseCase soldierUseCase = soldierRightOfPlayer(3, Direction.LEFT);
        int burstTime = (SoldierUseCase.BURST - 1) * (SoldierUseCase.SHOT_FRAMES + 1) + 1;

        frames(soldierUseCase, burstTime);
        long afterBurst = shotsSoFar();
        frames(soldierUseCase, SoldierUseCase.REST_FRAMES / 2);

        assertEquals(SoldierUseCase.BURST, afterBurst);
        assertEquals(SoldierUseCase.BURST, shotsSoFar(), "it rests after a burst");
    }

    private long shotsSoFar() {
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).count();
    }

    @Test
    void withItsBackToThePlayerItDoesNotSeeThem() {
        SoldierUseCase soldierUseCase = soldierRightOfPlayer(5, Direction.RIGHT);

        frames(soldierUseCase, 1);

        assertFalse(soldierUseCase.isAttacking());
        assertEquals(0, bulletsFlying());
    }

    @Test
    void tooFarAwayItDoesNotSeeThem() {
        SoldierUseCase soldierUseCase = soldierRightOfPlayer(9, Direction.LEFT);

        frames(soldierUseCase, 1);

        assertEquals(0, bulletsFlying());
    }

    @Test
    void veryCloseItHearsThePlayerAndTurns() {
        SoldierUseCase soldierUseCase = soldierRightOfPlayer(1, Direction.RIGHT);

        frames(soldierUseCase, 1);

        assertEquals(Direction.LEFT, soldierUseCase.direction());
        assertTrue(soldierUseCase.isAttacking());
    }

    @Test
    void itsBulletsHurtThePlayer() {
        SoldierUseCase soldierUseCase = soldierRightOfPlayer(3, Direction.LEFT);
        int life = playerUseCase.life().current();

        for (int i = 0; i < 20; i++) {
            soldierUseCase.update();
            for (EntityUseCase shot : game.world().projectilesHere()) {
                if (shot != null && shot.isAlive()) {
                    shot.update();
                }
            }
        }

        assertTrue(playerUseCase.life().current() < life);
    }
}
