package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import domain.model.pathfinding.GridPoint;
import domain.usecase.FakePorts;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Impact;
import domain.usecase.entity.Merchant;
import domain.usecase.entity.SeveredPart;
import domain.usecase.entity.SpriteSet;
import domain.usecase.entity.Surroundings;
import domain.usecase.animal.Pet;
import domain.usecase.animal.PetKind;
import domain.usecase.item.Heart;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.ManaCrystal;
import domain.usecase.machine.AiCore;
import domain.usecase.monster.Bandit;
import domain.usecase.monster.GreenSlime;
import domain.usecase.monster.PanelThief;
import domain.usecase.monster.Recruit;
import domain.usecase.monster.Robot;
import domain.usecase.monster.Soldier;
import domain.usecase.monster.Zombie;
import domain.usecase.projectile.Bottle;
import domain.usecase.projectile.Fireball;
import domain.usecase.projectile.Laser;
import domain.usecase.projectile.Rock;
import domain.usecase.projectile.Stone;
import domain.usecase.scene.ChangingLandmark;
import domain.usecase.villager.Gunsmith;
import domain.usecase.scene.Landmark;
import domain.usecase.scene.LandmarkKind;
import domain.model.errand.Errand;
import domain.usecase.monster.RobotKind;
import domain.usecase.projectile.Claw;
import domain.usecase.projectile.Missile;
import domain.usecase.quest.Collar;
import domain.usecase.quest.CollaredPet;
import domain.usecase.text.GameText;
import domain.usecase.vehicle.Truck;
import domain.usecase.villager.Cook;
import domain.usecase.villager.Neighbour;
import domain.usecase.villager.OldMan;
import domain.usecase.villager.Villager;

/**
 * Every item, NPC and monster can be created without a game window, and
 * every image it names exists in the resources.
 */
class EntitySpritesTest {

    private final SpriteRepository sprites = new SpriteRepository(48);

    static Stream<Function<Surroundings, Entity>> entities() {
        return Stream.of(Fireball::new, Rock::new, Stone::new, Bottle::new, Laser::new, Merchant::new, OldMan::new, Gunsmith::new,
                game -> new Villager(game, Neighbour.ELENA), game -> new Villager(game, Neighbour.NICO),
                game -> new Villager(game, Neighbour.RAMON), game -> new Villager(game, Neighbour.ANA),
                game -> new Villager(game, Neighbour.BRUNO),
                game -> new Villager(game, Neighbour.SAMUEL), game -> new Villager(game, Neighbour.LUCIA),
                game -> new Villager(game, Neighbour.SARA), game -> new Villager(game, Neighbour.IRENE),
                game -> new Villager(game, Neighbour.TOMAS), AiCore::new, game -> new Landmark(game, LandmarkKind.PLANE_WRECK),
                game -> new Landmark(game, LandmarkKind.SOLAR_ARRAY), game -> new Landmark(game, LandmarkKind.ARMY_TENT),
                game -> new Landmark(game, LandmarkKind.SINKHOLE), game -> new Landmark(game, LandmarkKind.LAB_LOG),
                game -> new Landmark(game, LandmarkKind.LAB_DIARY), game -> new Landmark(game, LandmarkKind.LAB_CONSOLE),
                game -> new Landmark(game, LandmarkKind.LAB_DOOR),
                game -> changed(game, LandmarkKind.PANEL_RACK, false), game -> changed(game, LandmarkKind.PANEL_RACK, true),
                game -> changed(game, LandmarkKind.COFFEE_MACHINE, false),
                game -> changed(game, LandmarkKind.COFFEE_MACHINE, true),
                game -> new Villager(game, Neighbour.ROGELIO),
                game -> new Pet(game, PetKind.DOG), game -> new Pet(game, PetKind.CAT),
                game -> new Pet(game, PetKind.COW), game -> new Pet(game, PetKind.SHEEP),
                game -> new Claw(game, GameText.ROBOT_SAPPER, 1), Missile::new, Cook::new, GreenSlime::new, Zombie::new, Robot::new, Bandit::new, Soldier::new, Recruit::new,
                game -> new PanelThief(game, List.of(new GridPoint(1, 1), new GridPoint(9, 9))));
    }

    private static Entity changed(Surroundings game, LandmarkKind kind, boolean isChanged) {
        Entity thing = new ChangingLandmark(game, kind, Errand.NONE, () -> isChanged);
        thing.setAction();
        return thing;
    }

    @ParameterizedTest
    @EnumSource(Collar.class)
    void everyAnimalWithACollarHasItsPictures(Collar who) {
        Entity animal = new CollaredPet(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))), who);

        assertTrue(animal.walkSprites().all().iterator().next().name().matches("animal/(cat_|puppy|wolf_collar).*"));
        animal.walkSprites().all().forEach(this::assertExists);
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

    @ParameterizedTest
    @EnumSource(RobotKind.class)
    void everyRobotHasItsPicturesInEachOfItsLives(RobotKind kind) {
        Robot robot = kind.build(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))));
        String name = robot.walkSprites().all().iterator().next().name().replaceAll("_(up|down|left|right)_.*", "");

        Stream.of("", "_ally", "_lit").forEach(life -> SpriteSet.striding(name + life, 8).all().forEach(this::assertExists));
        Stream.of("_fallen", "_ally_fallen").forEach(life -> assertExists(Sprite.tile(name + life)));
    }

    @ParameterizedTest
    @EnumSource(LandmarkKind.class)
    void everyLandmarkHasItsPicture(LandmarkKind kind) {
        new Landmark(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))), kind).walkSprites().all()
                .forEach(this::assertExists);
    }

    @Test
    void theTruckHasPicturesOfBeingDrivenAlsoOnTheBends() {
        Truck truck = new Truck(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))));

        assertEquals(24, truck.drivenPictures().size());
        truck.drivenPictures().forEach(this::assertExists);
    }

    @Test
    void theIntelligenceHasPicturesAwake() {
        Stream.of(1, 2).forEach(number -> assertExists(new Sprite("lab/ai_core_awake_" + number, 3, 3)));
    }

    @Test
    void thePicturesOfTheDeathsExist() {
        Stream.of("soldier", "bandit", "thief", "robot", "robot_ally")
                .forEach(who -> assertExists(Sprite.tile("monster/" + who + "_fallen")));
        assertExists(Sprite.tile("objects/machine_gun"));
        Stream.of("hollow", "fire", "blast", "shock").forEach(kind -> SpriteSet.walking("projectile/bullet_" + kind).all()
                .forEach(this::assertExists));
        assertExists(Sprite.tile("effect/vomit"));
        SpriteSet.striding("monster/thief_loot", 8).all().forEach(this::assertExists);
        SpriteSet.walking("projectile/beam").all().forEach(this::assertExists);
        SpriteSet.striding("monster/robot_ally", 8).all().forEach(this::assertExists);
        SpriteSet.striding("monster/robot_lit", 8).all().forEach(this::assertExists);
        Stream.of(1, 2, 3, 4).forEach(number -> assertExists(new Sprite("effect/explosion_" + number, 3, 3)));
    }

    @ParameterizedTest
    @ValueSource(strings = { "attack", "axe", "pick", "saw", "pistol", "mgun", "shotgun", "laser" })
    void thePlayerHasPicturesWithEveryWeapon(String weapon) {
        SpriteSet.swinging("player/boy_" + weapon, 2).all().forEach(this::assertExists);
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
