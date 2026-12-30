package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.projectile.BulletUseCase;

/** The vest stops shots, not bites, and does not last for ever. */
class BulletproofVestUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final BulletproofVestUseCase vest = new BulletproofVestUseCase(game.events());

    @BeforeEach
    void wearIt() {
        playerUseCase.inventory().add(vest);
        vest.useFromInventory(playerUseCase);
        playerUseCase.life().resetTo(12);
    }

    private void shoot() {
        playerUseCase.restoreLifeAndMana(); // No longer invincible from the last one
        BulletUseCase bulletUseCase = new BulletUseCase(game, 2, 0);
        bulletUseCase.face(Direction.LEFT);
        playerUseCase.combat().takeHit(bulletUseCase);
    }

    @Test
    void itStopsAShotAndWearsOut() {
        shoot();

        assertEquals(playerUseCase.life().max(), playerUseCase.life().current());
        assertEquals(BulletproofVestUseCase.SHOTS - 1, vest.shotsLeft());
    }

    @Test
    void itDoesNotStopABite() {
        playerUseCase.combat().takeHit(new ZombieUseCase(game));

        assertTrue(playerUseCase.life().current() < playerUseCase.life().max());
        assertEquals(BulletproofVestUseCase.SHOTS, vest.shotsLeft());
    }

    @Test
    void afterItsLastShotItIsGoneAndTheNextOneHurts() {
        for (int i = 0; i < BulletproofVestUseCase.SHOTS; i++) {
            shoot();
        }
        assertTrue(playerUseCase.equipment().vest().isEmpty());
        assertFalse(playerUseCase.inventory().items().contains(vest));

        shoot();

        assertTrue(playerUseCase.life().current() < playerUseCase.life().max());
    }

    @Test
    void aSpareOneTakesItsPlace() {
        new BulletproofVestUseCase(game.events()).pickUp(playerUseCase);
        for (int i = 0; i < BulletproofVestUseCase.SHOTS; i++) {
            shoot();
        }

        assertTrue(playerUseCase.isEquipped(vest));
        assertEquals(1, vest.amount());
        assertEquals(BulletproofVestUseCase.SHOTS, vest.shotsLeft());
    }

    @Test
    void choosingItAgainTakesItOff() {
        vest.useFromInventory(playerUseCase);

        assertTrue(playerUseCase.equipment().vest().isEmpty());
    }
}
