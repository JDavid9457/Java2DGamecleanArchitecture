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
import domain.usecase.entity.Impact;
import domain.usecase.entity.Player;
import domain.usecase.item.Battery;
import domain.usecase.item.LaserGun;
import domain.usecase.monster.Robot;
import domain.usecase.monster.Zombie;
import domain.usecase.monster.Monster;
import domain.usecase.text.GameText;

/** The laser gun spends batteries and blows up robots; a robot that just shuts down leaves its battery. */
class LaserGunTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;

    @BeforeEach
    void theGunInHand() {
        player.equip(new LaserGun(game.events()));
        player.face(Direction.RIGHT);
    }

    private <T extends Monster> T inFront(T monster) {
        monster.moveTo(player.worldX() + 3 * TILE, player.worldY());
        monster.stun(1000);
        game.world().monstersHere()[0] = monster;
        return monster;
    }

    private void shootAndWait() {
        player.pressEnter();
        for (int i = 0; i < 50; i++) {
            player.update();
            game.world().update();
        }
    }

    private boolean batteryOnTheFloor() {
        return Arrays.stream(game.world().objectsHere()).filter(Objects::nonNull).anyMatch(Battery.class::isInstance);
    }

    @Test
    void eachShotSpendsACharge() {
        player.pouch().add(Ammo.BATTERY, 10);
        player.pouch().add(Ammo.BULLET, 10);

        shootAndWait();

        assertEquals(9, player.pouch().count(Ammo.BATTERY));
        assertEquals(10, player.pouch().count(Ammo.BULLET));
        assertTrue(sounds.contains(SoundId.LASER));
        assertFalse(sounds.contains(SoundId.GUNSHOT));
    }

    @Test
    void withoutBatteryItOnlyClicks() {
        player.pouch().add(Ammo.BULLET, 10);

        shootAndWait();

        assertTrue(sounds.contains(SoundId.DRY_FIRE));
        assertFalse(sounds.contains(SoundId.LASER));
        assertTrue(GameText.NO_CHARGE_LINES.lines().contains(player.speech().line().orElse("")));
    }

    @Test
    void twoShotsBlowUpARobot() {
        player.pouch().add(Ammo.BATTERY, 10);
        Robot robot = inFront(new Robot(game));

        shootAndWait();
        assertFalse(robot.isDying());
        shootAndWait();
        assertTrue(robot.isDying());
        for (int i = 0; i < 80; i++) {
            game.world().update();
        }

        assertTrue(sounds.contains(SoundId.EXPLOSION));
        assertFalse(batteryOnTheFloor());
    }

    @Test
    void itHurtsTheOthersLikeAnyGun() {
        player.pouch().add(Ammo.BATTERY, 10);
        Zombie zombie = inFront(new Zombie(game));

        shootAndWait();

        assertEquals(zombie.life().max() - (player.attack() - zombie.defense()), zombie.life().current());
    }

    @Test
    void aRobotThatShutsDownLeavesItsBattery() {
        Robot robot = inFront(new Robot(game));
        robot.struck(Impact.of(player, Edge.CUTTING), 1);

        robot.dropLoot();

        assertTrue(batteryOnTheFloor());
    }

    @Test
    void aBatteryGivesTenCharges() {
        new Battery(game.events()).pickUp(player);

        assertEquals(10, player.pouch().count(Ammo.BATTERY));
    }
}
