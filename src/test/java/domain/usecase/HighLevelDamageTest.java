package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Explosion;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.RedPotion;
import domain.usecase.monster.Zombie;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.projectile.Bottle;
import domain.usecase.projectile.Bullet;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** However strong the player gets, enemies can still hurt them. */
class HighLevelDamageTest {

    private static final int SIX_HEARTS = 12;

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), new FakePorts.Input(),
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), events);
    private final Player player = game.player();

    @BeforeEach
    void aPlayerWithSixHearts() {
        player.growth().gainExp(200);
        for (int i = 0; i < 5; i++) {
            player.growth().checkLevelUp();
        }
        player.restoreLifeAndMana();
        assertEquals(SIX_HEARTS, player.life().current());
        assertTrue(player.defense() > 5, "stronger than any enemy");
    }

    private int lifeLostTo(Entity attacker) {
        int before = player.life().current();
        player.combat().takeHit(attacker);
        return before - player.life().current();
    }

    @Test
    void aBulletStillHurts() {
        assertEquals(1, lifeLostTo(new Bullet(game, 2, 0)));
    }

    @Test
    void aZombieHurtsMoreThanABullet() {
        assertEquals(2, lifeLostTo(new Zombie(game)));
    }

    @Test
    void itAlsoHurtsAfterDrinkingAPotion() {
        lifeLostTo(new Zombie(game));
        new RedPotion(events).useFromInventory(player);
        assertEquals(SIX_HEARTS, player.life().current());
        player.restoreLifeAndMana();
        assertEquals(1, lifeLostTo(new Bullet(game, 2, 0)));
    }

    @Test
    void anExplosionStillHurts() {
        Zombie origin = new Zombie(game);
        origin.moveTo(player.worldX(), player.worldY());
        Explosion.at(game, origin);
        assertEquals(SIX_HEARTS - 2, player.life().current());
    }

    @Test
    void whatDoesNoHarmStillDoesNone() {
        assertEquals(0, lifeLostTo(new Bottle(game)));
    }
}
