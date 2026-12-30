package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.ExplosionUseCase;
import domain.usecase.entity.FlamesUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.LaserGunUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.item.ShotgunUseCase;
import domain.usecase.item.WeaponUseCase;
import domain.usecase.monster.ZombieUseCase;

/** The shotgun, and the special bullets any gun takes once they are chosen with X. */
class SpecialRoundsTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void nobodyAround() {
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().npcsHere(), null);
        playerUseCase.face(Direction.RIGHT);
    }

    private List<EntityUseCase> flying() {
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).filter(EntityUseCase::isAlive)
                .toList();
    }

    private void shootWith(WeaponUseCase gun) {
        playerUseCase.equip(gun);
        playerUseCase.pressEnter();
        playerUseCase.update();
    }

    private ZombieUseCase zombieAt(int tilesRight, int pixelsDown) {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(playerUseCase.worldX() + tilesRight * TILE, playerUseCase.worldY() + pixelsDown);
        EntityUseCase[] monsters = game.world().monstersHere();
        monsters[Arrays.asList(monsters).indexOf(null)] = zombieUseCase;
        return zombieUseCase;
    }

    private void letThemFly() {
        for (int frame = 0; frame < 30; frame++) {
            flying().forEach(EntityUseCase::update);
        }
    }

    private ZombieUseCase hitWith(Ammo round) {
        playerUseCase.pouch().add(round, 1);
        playerUseCase.equip(new PistolUseCase(game.events()));
        playerUseCase.belongings().changeRounds();
        ZombieUseCase zombieUseCase = zombieAt(3, 0);
        shootWith(playerUseCase.weapon());
        letThemFly();
        return zombieUseCase;
    }

    @Test
    void theShotgunFiresFivePelletsWithOneShell() {
        playerUseCase.pouch().add(Ammo.SHELL, 2);

        shootWith(new ShotgunUseCase(game.events()));

        assertEquals(1, playerUseCase.pouch().count(Ammo.SHELL));
        assertEquals(5, flying().size());
    }

    @Test
    void thePelletsOpenLikeAFan() {
        playerUseCase.pouch().add(Ammo.SHELL, 1);
        shootWith(new ShotgunUseCase(game.events()));

        for (int frame = 0; frame < 10; frame++) {
            flying().forEach(EntityUseCase::update);
        }

        assertEquals(5, flying().stream().map(EntityUseCase::worldY).distinct().count());
    }

    @Test
    void theShotgunDoesNotReachFar() {
        playerUseCase.pouch().add(Ammo.SHELL, 1);
        ZombieUseCase far = zombieAt(7, 0);

        shootWith(new ShotgunUseCase(game.events()));
        letThemFly();

        assertEquals(far.life().max(), far.life().current());
        assertTrue(flying().isEmpty());
    }

    @Test
    void withoutShellsTheShotgunDoesNotFireBullets() {
        playerUseCase.pouch().add(Ammo.BULLET, 50);

        shootWith(new ShotgunUseCase(game.events()));

        assertEquals(50, playerUseCase.pouch().count(Ammo.BULLET));
        assertTrue(flying().isEmpty());
    }

    @Test
    void theKeyGoesThroughTheRoundsCarriedAndBackToTheCommonOnes() {
        PistolUseCase pistolUseCase = new PistolUseCase(game.events());
        playerUseCase.equip(pistolUseCase);
        playerUseCase.pouch().add(Ammo.INCENDIARY, 1);
        playerUseCase.pouch().add(Ammo.SHOCK, 1);

        assertEquals(Ammo.BULLET, playerUseCase.belongings().loadedRound(pistolUseCase));
        playerUseCase.belongings().changeRounds();
        assertEquals(Ammo.INCENDIARY, playerUseCase.belongings().loadedRound(pistolUseCase));
        playerUseCase.belongings().changeRounds();
        assertEquals(Ammo.SHOCK, playerUseCase.belongings().loadedRound(pistolUseCase));
        playerUseCase.belongings().changeRounds();
        assertEquals(Ammo.BULLET, playerUseCase.belongings().loadedRound(pistolUseCase));
    }

    @Test
    void whenTheSpecialOnesRunOutTheGunGoesOnWithTheCommonOnes() {
        playerUseCase.pouch().add(Ammo.HOLLOW_POINT, 1);
        playerUseCase.pouch().add(Ammo.BULLET, 5);
        PistolUseCase pistolUseCase = new PistolUseCase(game.events());
        playerUseCase.equip(pistolUseCase);
        playerUseCase.belongings().changeRounds();

        shootWith(pistolUseCase);

        assertEquals(0, playerUseCase.pouch().count(Ammo.HOLLOW_POINT));
        assertEquals(Ammo.BULLET, playerUseCase.belongings().loadedRound(pistolUseCase));
    }

    @Test
    void theLaserGunOnlyTakesBatteries() {
        LaserGunUseCase laser = new LaserGunUseCase(game.events());
        playerUseCase.pouch().add(Ammo.EXPLOSIVE, 5);
        playerUseCase.equip(laser);

        playerUseCase.belongings().changeRounds();

        assertEquals(Ammo.BATTERY, playerUseCase.belongings().loadedRound(laser));
    }

    @Test
    void hollowPointsHurtTwiceAsMuch() {
        playerUseCase.equip(new PistolUseCase(game.events()));
        playerUseCase.pouch().add(Ammo.BULLET, 1);
        ZombieUseCase first = zombieAt(3, 0);
        shootWith(playerUseCase.weapon());
        letThemFly();
        int common = first.life().max() - first.life().current();
        nobodyAround();
        for (int frame = 0; frame < 60; frame++) {
            playerUseCase.update();
        }

        ZombieUseCase second = hitWith(Ammo.HOLLOW_POINT);

        assertTrue(second.life().max() - second.life().current() > common);
    }

    @Test
    void incendiaryBulletsLeaveFire() {
        hitWith(Ammo.INCENDIARY);

        assertEquals(1, game.world().particles.stream().filter(FlamesUseCase.class::isInstance).count());
    }

    @Test
    void explosiveBulletsHurtEveryoneAround() {
        ZombieUseCase beside = zombieAt(3, TILE);

        ZombieUseCase hit = hitWith(Ammo.EXPLOSIVE);

        assertEquals(1, game.world().particles.stream().filter(ExplosionUseCase.class::isInstance).count());
        assertTrue(hit.life().current() < hit.life().max());
        assertTrue(beside.life().current() < beside.life().max());
    }

    @Test
    void shockBulletsStunWhoTheyHit() {
        ZombieUseCase zombieUseCase = hitWith(Ammo.SHOCK);

        assertTrue(zombieUseCase.isDazed());
        assertFalse(zombieUseCase.life().current() == zombieUseCase.life().max());
    }
}
