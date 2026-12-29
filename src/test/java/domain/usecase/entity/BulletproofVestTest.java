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
import domain.usecase.GameContext;
import domain.usecase.item.BulletproofVest;
import domain.usecase.monster.Zombie;
import domain.usecase.projectile.Bullet;

/** The vest stops shots, not bites, and does not last for ever. */
class BulletproofVestTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();
    private final BulletproofVest vest = new BulletproofVest(game.events());

    @BeforeEach
    void wearIt() {
        player.inventory().add(vest);
        vest.useFromInventory(player);
        player.life().resetTo(12);
    }

    private void shoot() {
        player.restoreLifeAndMana(); // No longer invincible from the last one
        Bullet bullet = new Bullet(game, 2, 0);
        bullet.face(Direction.LEFT);
        player.combat().takeHit(bullet);
    }

    @Test
    void itStopsAShotAndWearsOut() {
        shoot();

        assertEquals(player.life().max(), player.life().current());
        assertEquals(BulletproofVest.SHOTS - 1, vest.shotsLeft());
    }

    @Test
    void itDoesNotStopABite() {
        player.combat().takeHit(new Zombie(game));

        assertTrue(player.life().current() < player.life().max());
        assertEquals(BulletproofVest.SHOTS, vest.shotsLeft());
    }

    @Test
    void afterItsLastShotItIsGoneAndTheNextOneHurts() {
        for (int i = 0; i < BulletproofVest.SHOTS; i++) {
            shoot();
        }
        assertTrue(player.equipment().vest().isEmpty());
        assertFalse(player.inventory().items().contains(vest));

        shoot();

        assertTrue(player.life().current() < player.life().max());
    }

    @Test
    void aSpareOneTakesItsPlace() {
        new BulletproofVest(game.events()).pickUp(player);
        for (int i = 0; i < BulletproofVest.SHOTS; i++) {
            shoot();
        }

        assertTrue(player.isEquipped(vest));
        assertEquals(1, vest.amount());
        assertEquals(BulletproofVest.SHOTS, vest.shotsLeft());
    }

    @Test
    void choosingItAgainTakesItOff() {
        vest.useFromInventory(player);

        assertTrue(player.equipment().vest().isEmpty());
    }
}
