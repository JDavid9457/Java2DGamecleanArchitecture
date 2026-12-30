package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.ShieldGuardUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.monster.GreenSlimeUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Space held: the shield stops monsters and rocks that come from the front. */
class ShieldBlockTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());
    private final PlayerUseCase playerUseCase = game.player();

    // A slime one tile away from the player, on the given side
    private EntityUseCase slimeAt(Direction side) {
        EntityUseCase slime = new GreenSlimeUseCase(game);
        slime.moveTo(playerUseCase.worldX() + side.dx() * TILE, playerUseCase.worldY() + side.dy() * TILE);
        slime.face(side.opposite());
        game.world().monstersHere()[0] = slime;
        return slime;
    }

    // The slime throws its rock at the player; frames pass until the rock is gone
    private void rockFrom(EntityUseCase slime) {
        slime.projectile().launchFrom(slime);
        for (int frame = 0; frame < 30 && slime.projectile().isAlive(); frame++) {
            slime.projectile().update();
        }
    }

    private void raiseShieldFacing(Direction facing) {
        playerUseCase.face(facing);
        input.held.add(GameAction.GUARD);
        playerUseCase.update();
    }

    @Test
    void withTheShieldUpThePlayerStandsStill() {
        int x = playerUseCase.worldX();
        int y = playerUseCase.worldY();
        input.held.add(GameAction.UP);

        raiseShieldFacing(Direction.UP);
        playerUseCase.update();

        assertTrue(playerUseCase.guard().isUp());
        assertEquals(x, playerUseCase.worldX());
        assertEquals(y, playerUseCase.worldY());
    }

    @Test
    void aMonsterInFrontIsBlockedAndPushedBack() {
        EntityUseCase slime = slimeAt(Direction.LEFT);
        int life = playerUseCase.life().current();
        raiseShieldFacing(Direction.LEFT);

        assertTrue(playerUseCase.combat().takeHit(slime));

        assertEquals(life, playerUseCase.life().current());
        assertTrue(slime.isPushedBack());
        assertFalse(playerUseCase.isInvincible());
    }

    @Test
    void aMonsterBehindStillHurts() {
        EntityUseCase slime = slimeAt(Direction.RIGHT);
        int life = playerUseCase.life().current();
        raiseShieldFacing(Direction.LEFT);

        assertFalse(playerUseCase.combat().takeHit(slime));

        assertTrue(playerUseCase.life().current() < life);
    }

    @Test
    void withoutTheShieldAMonsterInFrontHurts() {
        EntityUseCase slime = slimeAt(Direction.LEFT);
        playerUseCase.face(Direction.LEFT);
        int life = playerUseCase.life().current();

        assertFalse(playerUseCase.combat().takeHit(slime));

        assertTrue(playerUseCase.life().current() < life);
    }

    @Test
    void aRockFromTheFrontBreaksAgainstTheShield() {
        EntityUseCase slime = slimeAt(Direction.UP);
        int life = playerUseCase.life().current();
        raiseShieldFacing(Direction.UP);

        rockFrom(slime);

        assertFalse(slime.projectile().isAlive());
        assertEquals(life, playerUseCase.life().current());
    }

    @Test
    void aRockFromBehindHurts() {
        EntityUseCase slime = slimeAt(Direction.DOWN);
        int life = playerUseCase.life().current();
        raiseShieldFacing(Direction.UP);

        rockFrom(slime);

        assertFalse(slime.projectile().isAlive());
        assertTrue(playerUseCase.life().current() < life);
    }

    // Pressed right before the hit: the slime is pushed back and left dazed
    @Test
    void raisingTheShieldJustInTimeIsAParryThatDazesTheMonster() {
        EntityUseCase slime = slimeAt(Direction.LEFT);
        raiseShieldFacing(Direction.LEFT);

        playerUseCase.combat().takeHit(slime);

        assertTrue(slime.isStunned());
        assertTrue(slime.isPushedBack());
    }

    @Test
    void holdingTheShieldUpForLongBlocksWithoutDazing() {
        EntityUseCase slime = slimeAt(Direction.LEFT);
        raiseShieldFacing(Direction.LEFT);
        for (int frame = 0; frame < ShieldGuardUseCase.PARRY_FRAMES; frame++) {
            playerUseCase.update();
        }

        assertTrue(playerUseCase.combat().takeHit(slime));

        assertFalse(slime.isStunned());
        assertTrue(slime.isPushedBack());
    }

    @Test
    void aDazedMonsterStandsStillAndDoesNotHurt() {
        EntityUseCase slime = slimeAt(Direction.LEFT);
        raiseShieldFacing(Direction.LEFT);
        playerUseCase.combat().takeHit(slime);
        for (int frame = 0; frame < 20; frame++) {
            slime.update(); // the push back ends
        }
        int x = slime.worldX();
        int y = slime.worldY();
        input.held.remove(GameAction.GUARD);
        playerUseCase.update();
        int life = playerUseCase.life().current();

        slime.update();

        assertEquals(x, slime.worldX());
        assertEquals(y, slime.worldY());
        assertFalse(playerUseCase.combat().takeHit(slime));
        assertEquals(life, playerUseCase.life().current());
    }

    @Test
    void theDazeWearsOff() {
        EntityUseCase slime = slimeAt(Direction.LEFT);
        raiseShieldFacing(Direction.LEFT);
        playerUseCase.combat().takeHit(slime);

        for (int frame = 0; frame < 200; frame++) {
            slime.update();
        }

        assertFalse(slime.isStunned());
    }

    @Test
    void lettingGoOfSpaceLowersTheShield() {
        raiseShieldFacing(Direction.DOWN);
        input.held.remove(GameAction.GUARD);

        playerUseCase.update();

        assertFalse(playerUseCase.guard().isUp());
    }
}
