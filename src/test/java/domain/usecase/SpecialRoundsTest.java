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
import domain.usecase.entity.Entity;
import domain.usecase.entity.Explosion;
import domain.usecase.entity.Flames;
import domain.usecase.entity.Player;
import domain.usecase.item.LaserGun;
import domain.usecase.item.Pistol;
import domain.usecase.item.Shotgun;
import domain.usecase.item.Weapon;
import domain.usecase.monster.Zombie;

/** The shotgun, and the special bullets any gun takes once they are chosen with X. */
class SpecialRoundsTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();

    @BeforeEach
    void nobodyAround() {
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().npcsHere(), null);
        player.face(Direction.RIGHT);
    }

    private List<Entity> flying() {
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).filter(Entity::isAlive).toList();
    }

    private void shootWith(Weapon gun) {
        player.equip(gun);
        player.pressEnter();
        player.update();
    }

    private Zombie zombieAt(int tilesRight, int pixelsDown) {
        Zombie zombie = new Zombie(game);
        zombie.moveTo(player.worldX() + tilesRight * TILE, player.worldY() + pixelsDown);
        Entity[] monsters = game.world().monstersHere();
        monsters[Arrays.asList(monsters).indexOf(null)] = zombie;
        return zombie;
    }

    private void letThemFly() {
        for (int frame = 0; frame < 30; frame++) {
            flying().forEach(Entity::update);
        }
    }

    private Zombie hitWith(Ammo round) {
        player.pouch().add(round, 1);
        player.equip(new Pistol(game.events()));
        player.belongings().changeRounds();
        Zombie zombie = zombieAt(3, 0);
        shootWith(player.weapon());
        letThemFly();
        return zombie;
    }

    @Test
    void theShotgunFiresFivePelletsWithOneShell() {
        player.pouch().add(Ammo.SHELL, 2);

        shootWith(new Shotgun(game.events()));

        assertEquals(1, player.pouch().count(Ammo.SHELL));
        assertEquals(5, flying().size());
    }

    @Test
    void thePelletsOpenLikeAFan() {
        player.pouch().add(Ammo.SHELL, 1);
        shootWith(new Shotgun(game.events()));

        for (int frame = 0; frame < 10; frame++) {
            flying().forEach(Entity::update);
        }

        assertEquals(5, flying().stream().map(Entity::worldY).distinct().count());
    }

    @Test
    void theShotgunDoesNotReachFar() {
        player.pouch().add(Ammo.SHELL, 1);
        Zombie far = zombieAt(7, 0);

        shootWith(new Shotgun(game.events()));
        letThemFly();

        assertEquals(far.life().max(), far.life().current());
        assertTrue(flying().isEmpty());
    }

    @Test
    void withoutShellsTheShotgunDoesNotFireBullets() {
        player.pouch().add(Ammo.BULLET, 50);

        shootWith(new Shotgun(game.events()));

        assertEquals(50, player.pouch().count(Ammo.BULLET));
        assertTrue(flying().isEmpty());
    }

    @Test
    void theKeyGoesThroughTheRoundsCarriedAndBackToTheCommonOnes() {
        Pistol pistol = new Pistol(game.events());
        player.equip(pistol);
        player.pouch().add(Ammo.INCENDIARY, 1);
        player.pouch().add(Ammo.SHOCK, 1);

        assertEquals(Ammo.BULLET, player.belongings().loadedRound(pistol));
        player.belongings().changeRounds();
        assertEquals(Ammo.INCENDIARY, player.belongings().loadedRound(pistol));
        player.belongings().changeRounds();
        assertEquals(Ammo.SHOCK, player.belongings().loadedRound(pistol));
        player.belongings().changeRounds();
        assertEquals(Ammo.BULLET, player.belongings().loadedRound(pistol));
    }

    @Test
    void whenTheSpecialOnesRunOutTheGunGoesOnWithTheCommonOnes() {
        player.pouch().add(Ammo.HOLLOW_POINT, 1);
        player.pouch().add(Ammo.BULLET, 5);
        Pistol pistol = new Pistol(game.events());
        player.equip(pistol);
        player.belongings().changeRounds();

        shootWith(pistol);

        assertEquals(0, player.pouch().count(Ammo.HOLLOW_POINT));
        assertEquals(Ammo.BULLET, player.belongings().loadedRound(pistol));
    }

    @Test
    void theLaserGunOnlyTakesBatteries() {
        LaserGun laser = new LaserGun(game.events());
        player.pouch().add(Ammo.EXPLOSIVE, 5);
        player.equip(laser);

        player.belongings().changeRounds();

        assertEquals(Ammo.BATTERY, player.belongings().loadedRound(laser));
    }

    @Test
    void hollowPointsHurtTwiceAsMuch() {
        player.equip(new Pistol(game.events()));
        player.pouch().add(Ammo.BULLET, 1);
        Zombie first = zombieAt(3, 0);
        shootWith(player.weapon());
        letThemFly();
        int common = first.life().max() - first.life().current();
        nobodyAround();
        for (int frame = 0; frame < 60; frame++) {
            player.update();
        }

        Zombie second = hitWith(Ammo.HOLLOW_POINT);

        assertTrue(second.life().max() - second.life().current() > common);
    }

    @Test
    void incendiaryBulletsLeaveFire() {
        hitWith(Ammo.INCENDIARY);

        assertEquals(1, game.world().particles.stream().filter(Flames.class::isInstance).count());
    }

    @Test
    void explosiveBulletsHurtEveryoneAround() {
        Zombie beside = zombieAt(3, TILE);

        Zombie hit = hitWith(Ammo.EXPLOSIVE);

        assertEquals(1, game.world().particles.stream().filter(Explosion.class::isInstance).count());
        assertTrue(hit.life().current() < hit.life().max());
        assertTrue(beside.life().current() < beside.life().max());
    }

    @Test
    void shockBulletsStunWhoTheyHit() {
        Zombie zombie = hitWith(Ammo.SHOCK);

        assertTrue(zombie.isDazed());
        assertFalse(zombie.life().current() == zombie.life().max());
    }
}
