package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Explosion;
import domain.usecase.entity.Impact;
import domain.usecase.entity.Player;

/** A broken robot beeps and blows up, and the blast hurts whoever is near: the player and other monsters. */
class ExplosionTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;

    private <T extends Monster> T put(int slot, T monster, int tilesRight) {
        monster.moveTo(player.worldX() + tilesRight * TILE, player.worldY());
        game.world().monstersHere()[slot] = monster;
        return monster;
    }

    // The laser gun has given it more than it can take
    private void overload(Robot robot) {
        robot.struck(Impact.of(player, Edge.ENERGY), 1);
        robot.startDying();
    }

    private void burnTheFuse(Monster robot, int frames) {
        for (int i = 0; i < frames; i++) {
            robot.updateDying();
        }
    }

    @Test
    void itBeepsBeforeItBlowsUp() {
        Robot robot = put(0, new Robot(game), 5);
        overload(robot);

        burnTheFuse(robot, ExplodingDeath.FUSE_FRAMES - 1);

        assertTrue(robot.isAlive());
        assertEquals(7, sounds.stream().filter(SoundId.BEEP::equals).count());
        assertFalse(sounds.contains(SoundId.EXPLOSION));

        burnTheFuse(robot, 1);

        assertFalse(robot.isAlive());
        assertTrue(sounds.contains(SoundId.EXPLOSION));
    }

    @Test
    void itHurtsThePlayerNearIt() {
        Robot robot = put(0, new Robot(game), 1);
        int before = player.life().current();

        Explosion.at(game, robot);

        assertTrue(player.life().current() < before);
        assertFalse(player.life().isEmpty(), "one blast does not kill a healthy player");
    }

    @Test
    void aPlayerWhoRanAwayIsSafe() {
        Robot robot = put(0, new Robot(game), 3);
        int before = player.life().current();

        Explosion.at(game, robot);

        assertEquals(before, player.life().current());
    }

    @Test
    void itHurtsTheMonstersNearItButNotTheFarOnes() {
        Robot robot = put(0, new Robot(game), 5);
        Zombie near = put(1, new Zombie(game), 6);
        Zombie far = put(2, new Zombie(game), 9);

        Explosion.at(game, robot);

        assertTrue(near.life().current() < near.life().max());
        assertEquals(far.life().max(), far.life().current());
    }

    @Test
    void oneRobotCanSetOffAnother() {
        Robot first = put(0, new Robot(game), 5);
        Robot second = put(1, new Robot(game), 6);
        second.life().drain(second.life().max() - 1);
        overload(first);

        burnTheFuse(first, ExplodingDeath.FUSE_FRAMES);

        assertTrue(second.isDying());
        burnTheFuse(second, ExplodingDeath.FUSE_FRAMES);
        assertEquals(2, sounds.stream().filter(SoundId.EXPLOSION::equals).count());
    }

    @Test
    void theBlastIsSeenForAMomentOnly() {
        Explosion.at(game, put(0, new Robot(game), 5));

        assertTrue(game.world().particles.stream().anyMatch(Explosion.class::isInstance));
        for (int i = 0; i < 30; i++) {
            game.world().update();
        }

        assertFalse(game.world().particles.stream().anyMatch(Explosion.class::isInstance));
    }
}
