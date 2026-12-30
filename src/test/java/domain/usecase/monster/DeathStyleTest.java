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

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.SeveredPartUseCase;
import domain.usecase.item.CashUseCase;
import domain.usecase.item.MachineGunUseCase;

/** Each enemy dies its own way, and all of them end up leaving the map. */
class DeathStyleTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;

    static Stream<Function<Surroundings, MonsterUseCase>> enemies() {
        return Stream.of(GreenSlimeUseCase::new, RobotUseCase::new, WarRobotUseCase::new, DroneRobotUseCase::new,
                BanditUseCase::new, SoldierUseCase::new);
    }

    private <T extends MonsterUseCase> T dyingFarAway(T monster) {
        monster.moveTo(playerUseCase.worldX() + 6 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[0] = monster;
        monster.startDying();
        return monster;
    }

    private long shotsOfASoldierWith(int roll) {
        SoldierUseCase soldierUseCase = dyingFarAway(new SoldierUseCase(game));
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
        soldierUseCase.useDeath(new FallingDeathUseCase(Sprite.tile("a"), MachineGunUseCase::new, fixed));
        for (int i = 0; i < 60; i++) {
            soldierUseCase.updateDying();
        }
        return sounds.stream().filter(SoundId.GUNSHOT::equals).count();
    }

    @ParameterizedTest
    @MethodSource("enemies")
    void everyEnemyLeavesTheMapInTheEnd(Function<Surroundings, MonsterUseCase> enemy) {
        dyingFarAway(enemy.apply(game));

        for (int i = 0; i < 180; i++) {
            game.world().update();
        }

        assertTrue(Arrays.stream(game.world().monstersHere()).allMatch(Objects::isNull));
    }

    @Test
    void theSlimeBurstsIntoDropsAtOnce() {
        GreenSlimeUseCase slime = dyingFarAway(new GreenSlimeUseCase(game));

        slime.updateDying();

        assertTrue(slime.isUnseen());
        assertEquals(16, game.world().particles.size());
        assertTrue(sounds.contains(SoundId.SPLASH));
    }

    @Test
    void theSoldierFallsAndLosesItsGun() {
        SoldierUseCase soldierUseCase = dyingFarAway(new SoldierUseCase(game));

        soldierUseCase.updateDying();

        assertEquals("monster/soldier_fallen", soldierUseCase.walkFrame().name());
        assertFalse(soldierUseCase.isAttacking());
        assertFalse(soldierUseCase.isUnseen());
        assertTrue(game.world().particles.stream().anyMatch(SeveredPartUseCase.class::isInstance));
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
        playerUseCase.setCoins(100);
        BanditUseCase banditUseCase = new BanditUseCase(game);
        banditUseCase.moveTo(playerUseCase.worldX() + TILE, playerUseCase.worldY());
        playerUseCase.combat().takeHit(banditUseCase);
        dyingFarAway(banditUseCase);

        for (int i = 0; i < 60 && banditUseCase.isAlive(); i++) {
            banditUseCase.updateDying();
        }
        Arrays.fill(game.world().objectsHere(), null);
        banditUseCase.dropLoot();

        assertTrue(sounds.contains(SoundId.COIN));
        long around = Arrays.stream(game.world().objectsHere()).filter(CashUseCase.class::isInstance)
                .filter(cash -> cash.worldX() != banditUseCase.worldX()
                || cash.worldY() != banditUseCase.worldY()).count();
        assertEquals(4, around);
    }

    @Test
    void theBanditFallsAndLiesThereForAWhile() {
        BanditUseCase banditUseCase = dyingFarAway(new BanditUseCase(game));

        for (int i = 0; i < 60; i++) {
            banditUseCase.updateDying();
            assertFalse(banditUseCase.isUnseen());
        }

        assertEquals("monster/bandit_fallen", banditUseCase.walkFrame().name());
        assertTrue(banditUseCase.isAlive());
    }

    @Test
    void aBanditThatStoleNothingShowsNoCoins() {
        BanditUseCase banditUseCase = dyingFarAway(new BanditUseCase(game));

        banditUseCase.updateDying();

        assertTrue(game.world().particles.isEmpty());
    }
}
