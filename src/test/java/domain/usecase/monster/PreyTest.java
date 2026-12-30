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
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.projectile.Bullet;

/** The enemies also go for a robot on the player's side, and can break it. */
class PreyTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Robot ally = new Robot(game);

    @BeforeEach
    void anAllyGuardingAPlaceFiveTilesAway() {
        ally.moveTo(player.worldX() + 5 * TILE, player.worldY());
        game.world().monstersHere()[0] = ally;
        ally.takeOver();
        ally.goTo(new GridPoint(player.worldX() / TILE + 5, player.worldY() / TILE));
    }

    private <T extends Monster> T enemyTilesRight(T enemy, int tiles) {
        enemy.moveTo(player.worldX() + tiles * TILE, player.worldY());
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
        assertSame(ally, enemyTilesRight(new Bandit(game), 8).senses().prey());
        assertSame(player, enemyTilesRight(new Bandit(game), 1).senses().prey());
    }

    @Test
    void withoutAlliesThePreyIsThePlayer() {
        game.world().monstersHere()[0] = new Robot(game);

        assertSame(player, enemyTilesRight(new Zombie(game), 8).senses().prey());
    }

    @Test
    void aZombieOnlyWantsTheLiving() {
        Zombie zombie = enemyTilesRight(new Zombie(game), 7);
        assertSame(player, zombie.senses().prey());

        frames(150);

        assertEquals(ally.life().max(), ally.life().current());
    }

    @Test
    void aSoldierShootsTheRobot() {
        enemyTilesRight(new Soldier(game), 10);

        frames(30);

        assertTrue(ally.life().current() < ally.life().max());
    }

    @Test
    void ifTheyBreakItItShutsDownAndNobodyGainsExperience() {
        ally.life().drain(ally.life().max() - 1);
        int exp = player.growth().progress().experience().exp();
        enemyTilesRight(new Soldier(game), 10);

        frames(30);
        assertTrue(ally.isDying());
        assertFalse(ally.isUnderControl());
        frames(150);

        assertFalse(ally.isAlive());
        assertEquals(exp, player.growth().progress().experience().exp());
        assertFalse(((FakePorts.Events) game.events()).sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void thePlayersBulletsFlyPastTheirRobot() {
        Zombie zombie = enemyTilesRight(new Zombie(game), 7);
        zombie.stun(1000);
        ally.stun(1000);
        Bullet bullet = new Bullet(game, 5, 0);
        player.face(Direction.RIGHT);
        bullet.launchFrom(player);

        for (int i = 0; i < 28; i++) {
            bullet.update();
        }

        assertEquals(ally.life().max(), ally.life().current());
        assertTrue(zombie.life().current() < zombie.life().max());
    }
}
