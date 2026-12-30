package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.character.Edge;
import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.text.GameText;
import domain.usecase.entity.ImpactUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.BatteryUseCase;
import domain.usecase.item.LaserGunUseCase;
import domain.usecase.monster.MonsterUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.monster.ZombieUseCase;

/** The laser gun spends batteries and blows up robots; a robot that just shuts down leaves its battery. */
class LaserGunUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;

    @BeforeEach
    void theGunInHand() {
        playerUseCase.equip(new LaserGunUseCase(game.events()));
        playerUseCase.face(Direction.RIGHT);
    }

    private <T extends MonsterUseCase> T inFront(T monster) {
        monster.moveTo(playerUseCase.worldX() + 3 * TILE, playerUseCase.worldY());
        monster.stun(1000);
        game.world().monstersHere()[0] = monster;
        return monster;
    }

    private void shootAndWait() {
        playerUseCase.pressEnter();
        for (int i = 0; i < 50; i++) {
            playerUseCase.update();
            game.world().update();
        }
    }

    private boolean batteryOnTheFloor() {
        return Arrays.stream(game.world().objectsHere()).filter(Objects::nonNull)
                .anyMatch(BatteryUseCase.class::isInstance);
    }

    @Test
    void eachShotSpendsACharge() {
        playerUseCase.pouch().add(Ammo.BATTERY, 10);
        playerUseCase.pouch().add(Ammo.BULLET, 10);

        shootAndWait();

        assertEquals(9, playerUseCase.pouch().count(Ammo.BATTERY));
        assertEquals(10, playerUseCase.pouch().count(Ammo.BULLET));
        assertTrue(sounds.contains(SoundId.LASER));
        assertFalse(sounds.contains(SoundId.GUNSHOT));
    }

    @Test
    void withoutBatteryItOnlyClicks() {
        playerUseCase.pouch().add(Ammo.BULLET, 10);

        shootAndWait();

        assertTrue(sounds.contains(SoundId.DRY_FIRE));
        assertFalse(sounds.contains(SoundId.LASER));
        assertTrue(GameText.NO_CHARGE_LINES.lines().contains(playerUseCase.speech().line().orElse("")));
    }

    @Test
    void twoShotsBlowUpARobot() {
        playerUseCase.pouch().add(Ammo.BATTERY, 10);
        RobotUseCase robotUseCase = inFront(new RobotUseCase(game));

        shootAndWait();
        assertFalse(robotUseCase.isDying());
        shootAndWait();
        assertTrue(robotUseCase.isDying());
        for (int i = 0; i < 80; i++) {
            game.world().update();
        }

        assertTrue(sounds.contains(SoundId.EXPLOSION));
        assertFalse(batteryOnTheFloor());
    }

    @Test
    void itHurtsTheOthersLikeAnyGun() {
        playerUseCase.pouch().add(Ammo.BATTERY, 10);
        ZombieUseCase zombieUseCase = inFront(new ZombieUseCase(game));

        shootAndWait();

        assertEquals(zombieUseCase.life().max() - (playerUseCase.attack() - zombieUseCase.defense()), zombieUseCase
                .life().current());
    }

    @Test
    void aRobotThatShutsDownLeavesItsBattery() {
        RobotUseCase robotUseCase = inFront(new RobotUseCase(game));
        robotUseCase.struck(ImpactUseCase.of(playerUseCase, Edge.CUTTING), 1);

        robotUseCase.dropLoot();

        assertTrue(batteryOnTheFloor());
    }

    @Test
    void aBatteryGivesTenCharges() {
        new BatteryUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(10, playerUseCase.pouch().count(Ammo.BATTERY));
    }
}
