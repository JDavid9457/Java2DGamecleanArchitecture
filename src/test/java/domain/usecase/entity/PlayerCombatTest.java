package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.monster.GreenSlime;
import domain.usecase.projectile.Grenade;
import domain.usecase.world.CollisionChecker;

class PlayerCombatTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();
    private final PlayerCombat combat = player.combat();

    private Entity slimeInSlot(int slot) {
        Entity slime = new GreenSlime(game);
        game.world().monstersHere()[slot] = slime;
        return slime;
    }

    @Test
    void aHitTakesLifeAndPushesTheMonsterBack() {
        Entity slime = slimeInSlot(0);
        int life = slime.life().current();

        combat.damageMonster(0, new PlayerCombat.Hit(3, 2, Impact.of(player, Edge.BLUNT)));

        assertTrue(slime.life().current() < life);
        assertTrue(slime.isInvincible());
        assertTrue(slime.isPushedBack());
        assertEquals(player.direction(), slime.direction());
    }

    @Test
    void aMonsterThatHasJustBeenHitIsNotHurtAgain() {
        Entity slime = slimeInSlot(0);
        slime.becomeInvincible();
        int life = slime.life().current();

        combat.damageMonster(0, new PlayerCombat.Hit(10, 0, Impact.of(player, Edge.BLUNT)));

        assertEquals(life, slime.life().current());
    }

    @Test
    void killingAMonsterGivesItsExperience() {
        Entity slime = slimeInSlot(0);

        combat.damageMonster(0, new PlayerCombat.Hit(100, 0, Impact.of(player, Edge.BLUNT)));

        assertTrue(slime.isDying());
        assertEquals(slime.exp(), player.exp());
    }

    @Test
    void touchingAMonsterHurtsThePlayerOnceUntilTheInvincibleTimeEnds() {
        slimeInSlot(0);
        int life = player.life().current();

        combat.contactMonster(0);
        int afterFirst = player.life().current();
        combat.contactMonster(0);

        assertTrue(afterFirst < life);
        assertEquals(afterFirst, player.life().current());
    }

    @Test
    void hittingSomethingThatThrowsNoSparksOnlyStopsIt() {
        Grenade grenade = new Grenade(game);
        game.world().projectilesHere()[0] = grenade;

        combat.damageProjectile(0);

        assertFalse(grenade.isAlive());
    }

    @Test
    void noHitDoesNothing() {
        int life = player.life().current();

        combat.contactMonster(CollisionChecker.NO_HIT);
        combat.damageMonster(CollisionChecker.NO_HIT, new PlayerCombat.Hit(5, 0, Impact.of(player, Edge.BLUNT)));
        combat.damageInteractiveTile(CollisionChecker.NO_HIT);
        combat.damageProjectile(CollisionChecker.NO_HIT);

        assertEquals(life, player.life().current());
        assertFalse(player.isInvincible());
    }
}
