package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.pathfinding.GridPoint;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.projectile.BulletUseCase;

/** The enemies also go for a robot on the player's side, and can break it. */
class PreyTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final RobotUseCase ally = new RobotUseCase(game);

    @BeforeEach
    void anAllyGuardingAPlaceFiveTilesAway() {
        ally.moveTo(playerUseCase.worldX() + 5 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[0] = ally;
        ally.takeOver();
        ally.goTo(new GridPoint(playerUseCase.worldX() / TILE + 5, playerUseCase.worldY() / TILE));
    }

    private <T extends MonsterUseCase> T enemyTilesRight(T enemy, int tiles) {
        enemy.moveTo(playerUseCase.worldX() + tiles * TILE, playerUseCase.worldY());
        enemy.face(Direction.LEFT);
        game.world().monstersHere()[1] = enemy;
        return enemy;
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.world().update();
        }
    }

    @Test
    void thePreyIsWhoeverIsCloser() {
        assertSame(ally, enemyTilesRight(new BanditUseCase(game), 8).senses().prey());
        assertSame(playerUseCase, enemyTilesRight(new BanditUseCase(game), 1).senses().prey());
    }

    @Test
    void withoutAlliesThePreyIsThePlayer() {
        game.world().monstersHere()[0] = new RobotUseCase(game);

        assertSame(playerUseCase, enemyTilesRight(new ZombieUseCase(game), 8).senses().prey());
    }

    @Test
    void aZombieOnlyWantsTheLiving() {
        ZombieUseCase zombieUseCase = enemyTilesRight(new ZombieUseCase(game), 7);
        assertSame(playerUseCase, zombieUseCase.senses().prey());

        frames(150);

        assertEquals(ally.life().max(), ally.life().current());
    }

    @Test
    void aSoldierShootsTheRobot() {
        enemyTilesRight(new SoldierUseCase(game), 10);

        frames(30);

        assertTrue(ally.life().current() < ally.life().max());
    }

    @Test
    void ifTheyBreakItItShutsDownAndNobodyGainsExperience() {
        ally.life().drain(ally.life().max() - 1);
        int exp = playerUseCase.growth().progress().experience().exp();
        enemyTilesRight(new SoldierUseCase(game), 10);

        frames(30);
        assertTrue(ally.isDying());
        assertFalse(ally.isUnderControl());
        frames(150);

        assertFalse(ally.isAlive());
        assertEquals(exp, playerUseCase.growth().progress().experience().exp());
        assertFalse(((FakePorts.Events) game.events()).sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void thePlayersBulletsFlyPastTheirRobot() {
        ZombieUseCase zombieUseCase = enemyTilesRight(new ZombieUseCase(game), 7);
        zombieUseCase.stun(1000);
        ally.stun(1000);
        BulletUseCase bulletUseCase = new BulletUseCase(game, 5, 0);
        playerUseCase.face(Direction.RIGHT);
        bulletUseCase.launchFrom(playerUseCase);

        for (int i = 0; i < 28; i++) {
            bulletUseCase.update();
        }

        assertEquals(ally.life().max(), ally.life().current());
        assertTrue(zombieUseCase.life().current() < zombieUseCase.life().max());
    }
}
