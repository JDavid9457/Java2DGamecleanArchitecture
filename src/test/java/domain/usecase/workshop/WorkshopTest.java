package domain.usecase.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.item.WeaponStat;
import domain.model.workshop.WorkshopRow;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.item.Item;
import domain.usecase.item.LaserGun;
import domain.usecase.item.MachineGun;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Pistol;
import domain.usecase.item.Shotgun;
import domain.usecase.item.Silencer;
import domain.usecase.item.Tuning;
import domain.usecase.item.Weapon;
import domain.usecase.item.WeaponKit;
import domain.usecase.monster.HunterBrain;
import domain.usecase.monster.Zombie;

/** Kits improve the numbers of a weapon, a silencer keeps it quiet, and the bullets are chosen. */
class WorkshopTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Workshop workshop = game.workshop();
    private final Pistol pistol = new Pistol(game.events());

    @BeforeEach
    void aPistolOnTheBench() {
        player.inventory().clear();
        carry(pistol, 1);
        player.equip(pistol);
        assertTrue(workshop.open(pistol));
    }

    private void carry(Item item, int amount) {
        item.setAmount(amount);
        player.inventory().add(item);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            player.update();
        }
    }

    @ParameterizedTest
    @EnumSource(value = WorkshopRow.class, names = { "DAMAGE", "POWER", "RATE", "RANGE" })
    void eachKitImprovesThatNumberUpToTheLimit(WorkshopRow row) {
        carry(new WeaponKit(game.events()), 5);
        WeaponStat stat = row.stat().orElseThrow();

        for (int level = 1; level <= Tuning.MOST; level++) {
            assertTrue(workshop.measure(stat, level) > workshop.measure(stat, level - 1), "level " + level);
            workshop.choose(row);
            assertEquals(level, pistol.tuning().level(stat));
        }
        workshop.choose(row);

        assertEquals(Tuning.MOST, pistol.tuning().level(stat));
        assertEquals(5 - Tuning.MOST, workshop.count(ItemId.WEAPON_KIT), "at its best the kit is not wasted");
        assertEquals("+3", pistol.mark());
    }

    @Test
    void whatItShowsIsWhatThePlayerDoes() {
        carry(new WeaponKit(game.events()), 1);
        double promised = workshop.measure(WeaponStat.DAMAGE, 1);
        int price = pistol.price();

        workshop.choose(WorkshopRow.DAMAGE);

        assertEquals(promised, player.attack());
        assertTrue(pistol.price() > price);
    }

    @Test
    void everyLevelOfEveryGunShootsFasterThanTheOneBefore() {
        for (Weapon gun : List.of(pistol, new MachineGun(game.events()), new Shotgun(game.events()),
                new LaserGun(game.events()))) {
            for (int level = 1; level <= Tuning.MOST; level++) {
                assertTrue(gun.measure(WeaponStat.RATE, level) > gun.measure(WeaponStat.RATE, level - 1), gun.name());
            }
        }
    }

    @Test
    void withoutAKitNothingImproves() {
        workshop.choose(WorkshopRow.POWER);

        assertEquals("", pistol.mark());
        assertFalse(workshop.notice().isEmpty(), "it says why");
    }

    @Test
    void onlyOneOfAStackIsImproved() {
        pistol.setAmount(3);
        carry(new WeaponKit(game.events()), 1);

        workshop.choose(WorkshopRow.DAMAGE);

        assertEquals(1, pistol.amount());
        assertEquals(1, player.inventory().items().stream()
                .filter(item -> item.id() == ItemId.PISTOL && item.mark().isEmpty() && item.amount() == 2).count());
    }

    @Test
    void withAFullBagAStackIsNotSplitAndTheKitIsKept() {
        pistol.setAmount(2);
        carry(new WeaponKit(game.events()), 1);
        while (!player.inventory().isFull()) {
            carry(new NormalSword(game.events()), 1);
        }

        workshop.choose(WorkshopRow.DAMAGE);

        assertEquals("", pistol.mark());
        assertEquals(1, workshop.count(ItemId.WEAPON_KIT));
    }

    @Test
    void eachWeaponShowsOnlyWhatFitsIt() {
        carry(new NormalSword(game.events()), 1);
        carry(new Shotgun(game.events()), 1);

        assertEquals(List.of(WorkshopRow.values()), workshop.rows());
        workshop.turnTo(1);
        assertEquals(List.of(WorkshopRow.DAMAGE, WorkshopRow.POWER, WorkshopRow.RATE), workshop.rows());
        workshop.turnTo(1);
        assertFalse(workshop.rows().contains(WorkshopRow.SILENCER));
        workshop.turnTo(1);
        assertEquals(pistol, workshop.weapon().orElseThrow());
    }

    @Test
    void theSilencerGoesOnAndComesOffAgain() {
        carry(new Silencer(game.events()), 1);

        workshop.choose(WorkshopRow.SILENCER);
        assertTrue(pistol.tuning().isSilenced());
        assertEquals(0, workshop.count(ItemId.SILENCER));

        workshop.choose(WorkshopRow.SILENCER);
        assertFalse(pistol.tuning().isSilenced());
        assertEquals(1, workshop.count(ItemId.SILENCER));
    }

    @Test
    void theBulletsAreChosenAmongThoseCarried() {
        player.pouch().add(Ammo.BULLET, 5);
        player.pouch().add(Ammo.EXPLOSIVE, 2);

        workshop.choose(WorkshopRow.ROUNDS);
        assertEquals(Ammo.EXPLOSIVE, player.belongings().loadedRound(pistol));

        workshop.choose(WorkshopRow.ROUNDS);
        assertEquals(Ammo.BULLET, player.belongings().loadedRound(pistol));
    }

    // A zombie seven tiles behind the player, too far to have noticed them
    private boolean comesAfterAShot(boolean silenced) {
        pistol.tuning().setSilenced(silenced);
        player.pouch().add(Ammo.BULLET, 1);
        player.face(Direction.RIGHT);
        Zombie zombie = new Zombie(game);
        zombie.moveTo(player.worldX() - 7 * TILE, player.worldY());
        game.world().monstersHere()[0] = zombie;
        HunterBrain brain = (HunterBrain) zombie.brain();
        assertFalse(brain.isChasing());

        player.pressEnter();
        player.update();

        return brain.isChasing();
    }

    @Test
    void aShotIsHeardAndWithTheSilencerItIsNot() {
        List<SoundId> sounds = ((FakePorts.Events) game.events()).sounds;

        assertTrue(comesAfterAShot(false));
        assertTrue(sounds.contains(SoundId.GUNSHOT));
        sounds.clear();
        frames(60);

        assertFalse(comesAfterAShot(true));
        assertTrue(sounds.contains(SoundId.SILENCED_SHOT));
        assertFalse(sounds.contains(SoundId.GUNSHOT));
    }

    // How many frames a bullet is in the air
    private int flightOfABullet() {
        Arrays.fill(game.world().projectilesHere(), null);
        player.pouch().add(Ammo.BULLET, 1);
        player.pressEnter();
        player.update();
        Entity bullet = Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).findFirst().orElseThrow();
        int flight = 0;
        while (bullet.isAlive()) {
            bullet.update();
            flight++;
        }
        frames(60);
        return flight;
    }

    @Test
    void withMoreRangeTheBulletFliesFarther() {
        int before = flightOfABullet();
        pistol.tuning().setLevel(WeaponStat.RANGE, 3);

        assertEquals(28, before);
        assertEquals(before + 9, flightOfABullet(), "three tiles more, at sixteen pixels a frame");
    }
}
