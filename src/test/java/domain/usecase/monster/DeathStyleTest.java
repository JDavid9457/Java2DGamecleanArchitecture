package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.entity.SeveredPart;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Cash;
import domain.usecase.item.MachineGun;

/** Each enemy dies its own way, and all of them end up leaving the map. */
class DeathStyleTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;

    static Stream<Function<Surroundings, Monster>> enemies() {
        return Stream.of(GreenSlime::new, Robot::new, WarRobot::new, DroneRobot::new, Bandit::new, Soldier::new);
    }

    private <T extends Monster> T dyingFarAway(T monster) {
        monster.moveTo(player.worldX() + 6 * TILE, player.worldY());
        game.world().monstersHere()[0] = monster;
        monster.startDying();
        return monster;
    }

    private long shotsOfASoldierWith(int roll) {
        Soldier soldier = dyingFarAway(new Soldier(game));
        RandomGenerator fixed = new RandomGenerator() {
            @Override
            public long nextLong() {
                return roll;
            }

            @Override
            public int nextInt(int bound) {
                return roll;
            }
        };
        soldier.useDeath(new FallingDeath(Sprite.tile("a"), MachineGun::new, fixed));
        for (int i = 0; i < 60; i++) {
            soldier.updateDying();
        }
        return sounds.stream().filter(SoundId.GUNSHOT::equals).count();
    }

    @ParameterizedTest
    @MethodSource("enemies")
    void everyEnemyLeavesTheMapInTheEnd(Function<Surroundings, Monster> enemy) {
        dyingFarAway(enemy.apply(game));

        for (int i = 0; i < 180; i++) {
            game.world().update();
        }

        assertTrue(Arrays.stream(game.world().monstersHere()).allMatch(Objects::isNull));
    }

    @Test
    void theSlimeBurstsIntoDropsAtOnce() {
        GreenSlime slime = dyingFarAway(new GreenSlime(game));

        slime.updateDying();

        assertTrue(slime.isUnseen());
        assertEquals(16, game.world().particles.size());
        assertTrue(sounds.contains(SoundId.SPLASH));
    }

    @Test
    void theSoldierFallsAndLosesItsGun() {
        Soldier soldier = dyingFarAway(new Soldier(game));

        soldier.updateDying();

        assertEquals("monster/soldier_fallen", soldier.walkFrame().name());
        assertFalse(soldier.isAttacking());
        assertFalse(soldier.isUnseen());
        assertTrue(game.world().particles.stream().anyMatch(SeveredPart.class::isInstance));
    }

    @Test
    void sometimesTheSoldierFiresALastBurstThatHurtsNobody() {
        assertEquals(3, shotsOfASoldierWith(0));
        assertTrue(Arrays.stream(game.world().projectilesHere()).allMatch(Objects::isNull));
    }

    @Test
    void mostTimesTheSoldierJustFalls() {
        assertEquals(0, shotsOfASoldierWith(1));
    }

    @Test
    void theStolenMoneyLandsAroundTheBandit() {
        player.setCoins(100);
        Bandit bandit = new Bandit(game);
        bandit.moveTo(player.worldX() + TILE, player.worldY());
        player.combat().takeHit(bandit);
        dyingFarAway(bandit);

        for (int i = 0; i < 60 && bandit.isAlive(); i++) {
            bandit.updateDying();
        }
        Arrays.fill(game.world().objectsHere(), null);
        bandit.dropLoot();

        assertTrue(sounds.contains(SoundId.COIN));
        long around = Arrays.stream(game.world().objectsHere()).filter(Cash.class::isInstance)
                .filter(cash -> cash.worldX() != bandit.worldX() || cash.worldY() != bandit.worldY()).count();
        assertEquals(4, around);
    }

    @Test
    void theBanditFallsAndLiesThereForAWhile() {
        Bandit bandit = dyingFarAway(new Bandit(game));

        for (int i = 0; i < 60; i++) {
            bandit.updateDying();
            assertFalse(bandit.isUnseen());
        }

        assertEquals("monster/bandit_fallen", bandit.walkFrame().name());
        assertTrue(bandit.isAlive());
    }

    @Test
    void aBanditThatStoleNothingShowsNoCoins() {
        Bandit bandit = dyingFarAway(new Bandit(game));

        bandit.updateDying();

        assertTrue(game.world().particles.isEmpty());
    }
}
