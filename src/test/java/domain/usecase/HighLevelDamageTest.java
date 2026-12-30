package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.ExplosionUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.RedPotionUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.projectile.BottleUseCase;
import domain.usecase.projectile.BulletUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** However strong the player gets, enemies can still hurt them. */
class HighLevelDamageTest {

    private static final int SIX_HEARTS = 12;

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(48, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), new FakePorts.Input(),
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), events);
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void aPlayerWithSixHearts() {
        playerUseCase.growth().gainExp(200);
        for (int i = 0; i < 5; i++) {
            playerUseCase.growth().checkLevelUp();
        }
        playerUseCase.restoreLifeAndMana();
        assertEquals(SIX_HEARTS, playerUseCase.life().current());
        assertTrue(playerUseCase.defense() > 5, "stronger than any enemy");
    }

    private int lifeLostTo(EntityUseCase attacker) {
        int before = playerUseCase.life().current();
        playerUseCase.combat().takeHit(attacker);
        return before - playerUseCase.life().current();
    }

    @Test
    void aBulletStillHurts() {
        assertEquals(2, lifeLostTo(new BulletUseCase(game, 2, 0)));
    }

    @Test
    void aZombieHurtsMoreThanABullet() {
        assertEquals(3, lifeLostTo(new ZombieUseCase(game)));
    }

    @Test
    void itAlsoHurtsAfterDrinkingAPotion() {
        lifeLostTo(new ZombieUseCase(game));
        new RedPotionUseCase(events).useFromInventory(playerUseCase);
        assertEquals(SIX_HEARTS, playerUseCase.life().current());
        playerUseCase.restoreLifeAndMana();
        assertEquals(2, lifeLostTo(new BulletUseCase(game, 2, 0)));
    }

    @Test
    void anExplosionStillHurts() {
        ZombieUseCase origin = new ZombieUseCase(game);
        origin.moveTo(playerUseCase.worldX(), playerUseCase.worldY());
        ExplosionUseCase.at(game, origin);
        assertEquals(SIX_HEARTS - 3, playerUseCase.life().current());
    }

    @Test
    void whatDoesNoHarmStillDoesNone() {
        assertEquals(0, lifeLostTo(new BottleUseCase(game)));
    }
}
