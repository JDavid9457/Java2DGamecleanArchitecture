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
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.LaserGunUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.item.NormalSwordUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.item.ShotgunUseCase;
import domain.usecase.item.SilencerUseCase;
import domain.usecase.item.TuningUseCase;
import domain.usecase.item.WeaponKitUseCase;
import domain.usecase.item.WeaponUseCase;
import domain.usecase.monster.HunterBrainUseCase;
import domain.usecase.monster.ZombieUseCase;

/** Kits improve the numbers of a weapon, a silencer keeps it quiet, and the bullets are chosen. */
class WorkshopUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final WorkshopUseCase workshopUseCase = game.workshop();
    private final PistolUseCase pistolUseCase = new PistolUseCase(game.events());

    @BeforeEach
    void aPistolOnTheBench() {
        playerUseCase.inventory().clear();
        carry(pistolUseCase, 1);
        playerUseCase.equip(pistolUseCase);
        assertTrue(workshopUseCase.open(pistolUseCase));
    }

    private void carry(ItemUseCase itemUseCase, int amount) {
        itemUseCase.setAmount(amount);
        playerUseCase.inventory().add(itemUseCase);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            playerUseCase.update();
        }
    }

    @ParameterizedTest
    @EnumSource(value = WorkshopRow.class, names = { "DAMAGE", "POWER", "RATE", "RANGE" })
    void eachKitImprovesThatNumberUpToTheLimit(WorkshopRow row) {
        carry(new WeaponKitUseCase(game.events()), 5);
        WeaponStat stat = row.stat().orElseThrow();

        for (int level = 1; level <= TuningUseCase.MOST; level++) {
            assertTrue(workshopUseCase.measure(stat, level) > workshopUseCase.measure(stat, level - 1), "level "
                    + level);
            workshopUseCase.choose(row);
            assertEquals(level, pistolUseCase.tuning().level(stat));
        }
        workshopUseCase.choose(row);

        assertEquals(TuningUseCase.MOST, pistolUseCase.tuning().level(stat));
        assertEquals(5 - TuningUseCase.MOST, workshopUseCase.count(ItemId.WEAPON_KIT),
                "at its best the kit is not wasted");
        assertEquals("+3", pistolUseCase.mark());
    }

    @Test
    void whatItShowsIsWhatThePlayerDoes() {
        carry(new WeaponKitUseCase(game.events()), 1);
        double promised = workshopUseCase.measure(WeaponStat.DAMAGE, 1);
        int price = pistolUseCase.price();

        workshopUseCase.choose(WorkshopRow.DAMAGE);

        assertEquals(promised, playerUseCase.attack());
        assertTrue(pistolUseCase.price() > price);
    }

    @Test
    void everyLevelOfEveryGunShootsFasterThanTheOneBefore() {
        for (WeaponUseCase gun : List.of(pistolUseCase, new MachineGunUseCase(game.events()), new ShotgunUseCase(game
                .events()),
                new LaserGunUseCase(game.events()))) {
            for (int level = 1; level <= TuningUseCase.MOST; level++) {
                assertTrue(gun.measure(WeaponStat.RATE, level) > gun.measure(WeaponStat.RATE, level - 1), gun.name());
            }
        }
    }

    @Test
    void withoutAKitNothingImproves() {
        workshopUseCase.choose(WorkshopRow.POWER);

        assertEquals("", pistolUseCase.mark());
        assertFalse(workshopUseCase.notice().isEmpty(), "it says why");
    }

    @Test
    void onlyOneOfAStackIsImproved() {
        pistolUseCase.setAmount(3);
        carry(new WeaponKitUseCase(game.events()), 1);

        workshopUseCase.choose(WorkshopRow.DAMAGE);

        assertEquals(1, pistolUseCase.amount());
        assertEquals(1, playerUseCase.inventory().items().stream()
                .filter(itemUseCase -> itemUseCase.id() == ItemId.PISTOL && itemUseCase.mark().isEmpty()
                && itemUseCase.amount() == 2).count());
    }

    @Test
    void withAFullBagAStackIsNotSplitAndTheKitIsKept() {
        pistolUseCase.setAmount(2);
        carry(new WeaponKitUseCase(game.events()), 1);
        while (!playerUseCase.inventory().isFull()) {
            carry(new NormalSwordUseCase(game.events()), 1);
        }

        workshopUseCase.choose(WorkshopRow.DAMAGE);

        assertEquals("", pistolUseCase.mark());
        assertEquals(1, workshopUseCase.count(ItemId.WEAPON_KIT));
    }

    @Test
    void eachWeaponShowsOnlyWhatFitsIt() {
        carry(new NormalSwordUseCase(game.events()), 1);
        carry(new ShotgunUseCase(game.events()), 1);

        assertEquals(List.of(WorkshopRow.values()), workshopUseCase.rows());
        workshopUseCase.turnTo(1);
        assertEquals(List.of(WorkshopRow.DAMAGE, WorkshopRow.POWER, WorkshopRow.RATE), workshopUseCase.rows());
        workshopUseCase.turnTo(1);
        assertFalse(workshopUseCase.rows().contains(WorkshopRow.SILENCER));
        workshopUseCase.turnTo(1);
        assertEquals(pistolUseCase, workshopUseCase.weapon().orElseThrow());
    }

    @Test
    void theSilencerGoesOnAndComesOffAgain() {
        carry(new SilencerUseCase(game.events()), 1);

        workshopUseCase.choose(WorkshopRow.SILENCER);
        assertTrue(pistolUseCase.tuning().isSilenced());
        assertEquals(0, workshopUseCase.count(ItemId.SILENCER));

        workshopUseCase.choose(WorkshopRow.SILENCER);
        assertFalse(pistolUseCase.tuning().isSilenced());
        assertEquals(1, workshopUseCase.count(ItemId.SILENCER));
    }

    @Test
    void theBulletsAreChosenAmongThoseCarried() {
        playerUseCase.pouch().add(Ammo.BULLET, 5);
        playerUseCase.pouch().add(Ammo.EXPLOSIVE, 2);

        workshopUseCase.choose(WorkshopRow.ROUNDS);
        assertEquals(Ammo.EXPLOSIVE, playerUseCase.belongings().loadedRound(pistolUseCase));

        workshopUseCase.choose(WorkshopRow.ROUNDS);
        assertEquals(Ammo.BULLET, playerUseCase.belongings().loadedRound(pistolUseCase));
    }

    // A zombie seven tiles behind the player, too far to have noticed them
    private boolean comesAfterAShot(boolean silenced) {
        pistolUseCase.tuning().setSilenced(silenced);
        playerUseCase.pouch().add(Ammo.BULLET, 1);
        playerUseCase.face(Direction.RIGHT);
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(playerUseCase.worldX() - 7 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[0] = zombieUseCase;
        HunterBrainUseCase brain = (HunterBrainUseCase) zombieUseCase.brain();
        assertFalse(brain.isChasing());

        playerUseCase.pressEnter();
        playerUseCase.update();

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
        playerUseCase.pouch().add(Ammo.BULLET, 1);
        playerUseCase.pressEnter();
        playerUseCase.update();
        EntityUseCase bullet = Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).findFirst()
                .orElseThrow();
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
        pistolUseCase.tuning().setLevel(WeaponStat.RANGE, 3);

        assertEquals(28, before);
        assertEquals(before + 9, flightOfABullet(), "three tiles more, at sixteen pixels a frame");
    }
}
