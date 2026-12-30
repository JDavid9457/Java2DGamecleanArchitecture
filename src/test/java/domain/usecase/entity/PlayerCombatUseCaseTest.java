package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.projectile.GrenadeUseCase;
import domain.usecase.world.CollisionCheckerUseCase;

class PlayerCombatUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final PlayerCombatUseCase combat = playerUseCase.combat();

    private EntityUseCase slimeInSlot(int slot) {
        EntityUseCase slime = new GreenSlimeUseCase(game);
        game.world().monstersHere()[slot] = slime;
        return slime;
    }

    @Test
    void aHitTakesLifeAndPushesTheMonsterBack() {
        EntityUseCase slime = slimeInSlot(0);
        int life = slime.life().current();

        combat.damageMonster(0, new PlayerCombatUseCase.Hit(3, 2, ImpactUseCase.of(playerUseCase, Edge.BLUNT)));

        assertTrue(slime.life().current() < life);
        assertTrue(slime.isInvincible());
        assertTrue(slime.isPushedBack());
        assertEquals(playerUseCase.direction(), slime.direction());
    }

    @Test
    void aMonsterThatHasJustBeenHitIsNotHurtAgain() {
        EntityUseCase slime = slimeInSlot(0);
        slime.becomeInvincible();
        int life = slime.life().current();

        combat.damageMonster(0, new PlayerCombatUseCase.Hit(10, 0, ImpactUseCase.of(playerUseCase, Edge.BLUNT)));

        assertEquals(life, slime.life().current());
    }

    @Test
    void killingAMonsterGivesItsExperience() {
        EntityUseCase slime = slimeInSlot(0);

        combat.damageMonster(0, new PlayerCombatUseCase.Hit(100, 0, ImpactUseCase.of(playerUseCase, Edge.BLUNT)));

        assertTrue(slime.isDying());
        assertEquals(slime.exp(), playerUseCase.exp());
    }

    @Test
    void touchingAMonsterHurtsThePlayerOnceUntilTheInvincibleTimeEnds() {
        slimeInSlot(0);
        int life = playerUseCase.life().current();

        combat.contactMonster(0);
        int afterFirst = playerUseCase.life().current();
        combat.contactMonster(0);

        assertTrue(afterFirst < life);
        assertEquals(afterFirst, playerUseCase.life().current());
    }

    @Test
    void hittingSomethingThatThrowsNoSparksOnlyStopsIt() {
        GrenadeUseCase grenadeUseCase = new GrenadeUseCase(game);
        game.world().projectilesHere()[0] = grenadeUseCase;

        combat.damageProjectile(0);

        assertFalse(grenadeUseCase.isAlive());
    }

    @Test
    void noHitDoesNothing() {
        int life = playerUseCase.life().current();

        combat.contactMonster(CollisionCheckerUseCase.NO_HIT);
        combat.damageMonster(CollisionCheckerUseCase.NO_HIT, new PlayerCombatUseCase.Hit(5, 0, ImpactUseCase
                .of(playerUseCase, Edge.BLUNT)));
        combat.damageInteractiveTile(CollisionCheckerUseCase.NO_HIT);
        combat.damageProjectile(CollisionCheckerUseCase.NO_HIT);

        assertEquals(life, playerUseCase.life().current());
        assertFalse(playerUseCase.isInvincible());
    }
}
