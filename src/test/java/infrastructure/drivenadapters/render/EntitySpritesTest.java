package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import domain.model.character.BodyPart;
import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.usecase.FakePorts;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Impact;
import domain.usecase.entity.Merchant;
import domain.usecase.entity.OldMan;
import domain.usecase.entity.SeveredPart;
import domain.usecase.entity.SpriteSet;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Heart;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.ManaCrystal;
import domain.usecase.monster.Bandit;
import domain.usecase.monster.GreenSlime;
import domain.usecase.monster.Robot;
import domain.usecase.monster.Soldier;
import domain.usecase.monster.Zombie;
import domain.usecase.projectile.Bottle;
import domain.usecase.projectile.Fireball;
import domain.usecase.projectile.Laser;
import domain.usecase.projectile.Rock;
import domain.usecase.projectile.Stone;

/**
 * Every item, NPC and monster can be created without a game window, and
 * every image it names exists in the resources.
 */
class EntitySpritesTest {

    private final SpriteRepository sprites = new SpriteRepository(48);

    static Stream<Function<Surroundings, Entity>> entities() {
        return Stream.of(Fireball::new, Rock::new, Stone::new, Bottle::new, Laser::new, Merchant::new, OldMan::new,
                GreenSlime::new, Zombie::new, Robot::new, Bandit::new, Soldier::new);
    }

    @ParameterizedTest
    @MethodSource("entities")
    void everySpriteOfTheEntityExists(Function<Surroundings, Entity> create) {
        Entity entity = create.apply(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))));

        entity.walkSprites().all().forEach(this::assertExists);
    }

    @Test
    void theSoldierHasPicturesOfAimingInEveryDirection() {
        SpriteSet aiming = SpriteSet.swinging("monster/soldier_aim", 2);

        assertEquals(8, aiming.all().size());
        aiming.all().forEach(this::assertExists);
    }

    @Test
    void thePicturesOfTheDeathsExist() {
        assertExists(Sprite.tile("monster/soldier_fallen"));
        assertExists(Sprite.tile("objects/machine_gun"));
        SpriteSet.walking("projectile/beam").all().forEach(this::assertExists);
        SpriteSet.swinging("player/boy_laser", 2).all().forEach(this::assertExists);
        SpriteSet.walking("monster/robot_ally").all().forEach(this::assertExists);
        SpriteSet.walking("monster/robot_lit").all().forEach(this::assertExists);
        Stream.of(1, 2, 3, 4).forEach(number -> assertExists(new Sprite("effect/explosion_" + number, 3, 3)));
    }

    // Every mix of lost parts: bit 0 the legs, 1 and 2 the arms, 3 the head
    private static void maim(Entity whole, int lost) {
        List<Impact> hits = List.of(new Impact(Direction.RIGHT, -48, 20, Edge.CUTTING), new Impact(Direction.UP, 20, 48, Edge.CUTTING),
                new Impact(Direction.UP, -20, 48, Edge.CUTTING), new Impact(Direction.UP, 0, 48, Edge.CUTTING));
        for (int i = 0; i < hits.size(); i++) {
            if ((lost >> i & 1) == 1) {
                whole.struck(hits.get(i), 100);
            }
        }
    }

    private void assertPartsExist(Surroundings game) {
        game.world().particles.stream().filter(SeveredPart.class::isInstance)
                .forEach(part -> part.walkSprites().all().forEach(this::assertExists));
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15 })
    void theZombieHasPicturesWithoutAnyOfItsParts(int lost) {
        Surroundings game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
        Zombie zombie = new Zombie(game);

        maim(zombie, lost);

        assertEquals(Integer.bitCount(lost), Stream.of(BodyPart.values()).filter(part -> !zombie.has(part)).count());
        zombie.walkSprites().all().forEach(this::assertExists);
        assertPartsExist(game);
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15 })
    void theRobotHasPicturesWithoutAnyOfItsParts(int lost) {
        Surroundings game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
        Robot robot = new Robot(game);

        maim(robot, lost);

        assertEquals(Integer.bitCount(lost), Stream.of(BodyPart.values()).filter(part -> !robot.has(part)).count());
        robot.walkSprites().all().forEach(this::assertExists);
        assertPartsExist(game);
    }

    // On the player's side, and beeping before it blows up
    @ParameterizedTest
    @ValueSource(ints = { 0, 1, 2, 3, 4, 5, 6, 7 })
    void aMaimedRobotCanBeAnAllyAndBlowUp(int lost) {
        Robot robot = new Robot(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))));
        maim(robot, lost);

        robot.obey(HackOrder.ALLY);
        robot.walkSprites().all().forEach(this::assertExists);

        robot.struck(new Impact(Direction.UP, 0, 48, Edge.ENERGY), 1);
        robot.startDying();
        robot.updateDying();
        robot.walkSprites().all().forEach(this::assertExists);
    }

    @ParameterizedTest
    @EnumSource(ItemId.class)
    void theImageOfEveryItemExists(ItemId id) {
        assertExists(new ItemCatalog(new FakePorts.Events()).create(id).image());
    }

    @Test
    void theImagesOfTheLifeAndManaBarsExist() {
        Stream.of(Heart.FULL, Heart.HALF, Heart.BLANK, ManaCrystal.FULL, ManaCrystal.BLANK).forEach(this::assertExists);
    }

    private void assertExists(Sprite sprite) {
        assertNotNull(assertDoesNotThrow(() -> sprites.image(sprite), sprite.name()));
    }
}
