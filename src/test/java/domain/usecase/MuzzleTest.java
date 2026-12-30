package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;

import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.item.LaserGunUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.item.ShotgunUseCase;
import domain.usecase.projectile.StoneUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The shots of every gun come out of its muzzle, not of the hip. */
class MuzzleTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));

    // Shoots once that way and returns the bullet, before it moves
    private EntityUseCase shoot(GunUseCase gun, Direction aim) {
        Arrays.fill(game.world().projectilesHere(), null);
        game.player().equip(gun);
        game.player().face(aim);
        game.player().pouch().add(gun.ammo(), 5);
        game.player().pressEnter();
        game.player().update();
        while (game.player().isAttacking()) {
            game.player().update();
        }
        return Arrays.stream(game.world().projectilesHere()).filter(Objects::nonNull).findFirst().orElseThrow();
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void theyStartAheadAndNeverLeaveTheirPath(Direction aim) {
        for (GunUseCase gun : new GunUseCase[] { new PistolUseCase(game.events()), new MachineGunUseCase(game.events()),
                new ShotgunUseCase(game.events()), new LaserGunUseCase(game.events()) }) {
            EntityUseCase shot = shoot(gun, aim);
            int ahead = gun.muzzle().ahead(aim);

            assertEquals(game.player().worldX() + aim.dx() * ahead, shot.worldX(), gun.name());
            assertEquals(game.player().worldY() + aim.dy() * ahead, shot.worldY(), gun.name());
        }
    }

    @Test
    void aimingToOneSideTheyAreSeenAtTheHeightOfTheGun() {
        EntityUseCase shot = shoot(new PistolUseCase(game.events()), Direction.LEFT);

        assertTrue(shot.shiftY() < 0);
        assertEquals(0, shot.shiftX());
    }

    @Test
    void aStoneIsThrownByHandEvenWithAGun() {
        game.player().equip(new PistolUseCase(game.events()));
        game.player().pouch().add(Ammo.STONE, 1);
        StoneUseCase stone = new StoneUseCase(game);

        stone.launchFrom(game.player());

        assertEquals(game.player().worldX(), stone.worldX());
        assertEquals(0, stone.shiftY());
    }
}
