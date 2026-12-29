package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.entity.ShieldGuard;
import domain.usecase.input.UiState;
import domain.usecase.monster.GreenSlime;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Space held: the shield stops monsters and rocks that come from the front. */
class ShieldBlockTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), new FakePorts.Events());
    private final Player player = game.player();

    // A slime one tile away from the player, on the given side
    private Entity slimeAt(Direction side) {
        Entity slime = new GreenSlime(game);
        slime.moveTo(player.worldX() + side.dx() * TILE, player.worldY() + side.dy() * TILE);
        slime.face(side.opposite());
        game.world().monstersHere()[0] = slime;
        return slime;
    }

    // The slime throws its rock at the player; frames pass until the rock is gone
    private void rockFrom(Entity slime) {
        slime.projectile().launchFrom(slime);
        for (int frame = 0; frame < 30 && slime.projectile().isAlive(); frame++) {
            slime.projectile().update();
        }
    }

    private void raiseShieldFacing(Direction facing) {
        player.face(facing);
        input.held.add(GameAction.GUARD);
        player.update();
    }

    @Test
    void withTheShieldUpThePlayerStandsStill() {
        int x = player.worldX();
        int y = player.worldY();
        input.held.add(GameAction.UP);

        raiseShieldFacing(Direction.UP);
        player.update();

        assertTrue(player.guard().isUp());
        assertEquals(x, player.worldX());
        assertEquals(y, player.worldY());
    }

    @Test
    void aMonsterInFrontIsBlockedAndPushedBack() {
        Entity slime = slimeAt(Direction.LEFT);
        int life = player.life().current();
        raiseShieldFacing(Direction.LEFT);

        assertTrue(player.combat().takeHit(slime));

        assertEquals(life, player.life().current());
        assertTrue(slime.isPushedBack());
        assertFalse(player.isInvincible());
    }

    @Test
    void aMonsterBehindStillHurts() {
        Entity slime = slimeAt(Direction.RIGHT);
        int life = player.life().current();
        raiseShieldFacing(Direction.LEFT);

        assertFalse(player.combat().takeHit(slime));

        assertTrue(player.life().current() < life);
    }

    @Test
    void withoutTheShieldAMonsterInFrontHurts() {
        Entity slime = slimeAt(Direction.LEFT);
        player.face(Direction.LEFT);
        int life = player.life().current();

        assertFalse(player.combat().takeHit(slime));

        assertTrue(player.life().current() < life);
    }

    @Test
    void aRockFromTheFrontBreaksAgainstTheShield() {
        Entity slime = slimeAt(Direction.UP);
        int life = player.life().current();
        raiseShieldFacing(Direction.UP);

        rockFrom(slime);

        assertFalse(slime.projectile().isAlive());
        assertEquals(life, player.life().current());
    }

    @Test
    void aRockFromBehindHurts() {
        Entity slime = slimeAt(Direction.DOWN);
        int life = player.life().current();
        raiseShieldFacing(Direction.UP);

        rockFrom(slime);

        assertFalse(slime.projectile().isAlive());
        assertTrue(player.life().current() < life);
    }

    // Pressed right before the hit: the slime is pushed back and left dazed
    @Test
    void raisingTheShieldJustInTimeIsAParryThatDazesTheMonster() {
        Entity slime = slimeAt(Direction.LEFT);
        raiseShieldFacing(Direction.LEFT);

        player.combat().takeHit(slime);

        assertTrue(slime.isStunned());
        assertTrue(slime.isPushedBack());
    }

    @Test
    void holdingTheShieldUpForLongBlocksWithoutDazing() {
        Entity slime = slimeAt(Direction.LEFT);
        raiseShieldFacing(Direction.LEFT);
        for (int frame = 0; frame < ShieldGuard.PARRY_FRAMES; frame++) {
            player.update();
        }

        assertTrue(player.combat().takeHit(slime));

        assertFalse(slime.isStunned());
        assertTrue(slime.isPushedBack());
    }

    @Test
    void aDazedMonsterStandsStillAndDoesNotHurt() {
        Entity slime = slimeAt(Direction.LEFT);
        raiseShieldFacing(Direction.LEFT);
        player.combat().takeHit(slime);
        for (int frame = 0; frame < 20; frame++) {
            slime.update(); // the push back ends
        }
        int x = slime.worldX();
        int y = slime.worldY();
        input.held.remove(GameAction.GUARD);
        player.update();
        int life = player.life().current();

        slime.update();

        assertEquals(x, slime.worldX());
        assertEquals(y, slime.worldY());
        assertFalse(player.combat().takeHit(slime));
        assertEquals(life, player.life().current());
    }

    @Test
    void theDazeWearsOff() {
        Entity slime = slimeAt(Direction.LEFT);
        raiseShieldFacing(Direction.LEFT);
        player.combat().takeHit(slime);

        for (int frame = 0; frame < 200; frame++) {
            slime.update();
        }

        assertFalse(slime.isStunned());
    }

    @Test
    void lettingGoOfSpaceLowersTheShield() {
        raiseShieldFacing(Direction.DOWN);
        input.held.remove(GameAction.GUARD);

        player.update();

        assertFalse(player.guard().isUp());
    }
}
