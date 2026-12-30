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

import domain.usecase.entity.gateway.Surroundings;
import domain.model.animal.PetKind;
import domain.model.character.BodyPart;
import domain.model.character.Edge;
import domain.model.errand.gateway.Errand;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.model.pathfinding.GridPoint;
import domain.model.scene.LandmarkKind;
import domain.model.text.GameText;
import domain.model.villager.Neighbour;
import domain.usecase.FakePorts;
import domain.usecase.animal.PetUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.ImpactUseCase;
import domain.usecase.entity.MerchantUseCase;
import domain.usecase.entity.SeveredPartUseCase;
import domain.usecase.entity.SpriteSetUseCase;
import domain.usecase.item.HeartUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ManaCrystalUseCase;
import domain.usecase.machine.AiCoreUseCase;
import domain.usecase.monster.BanditUseCase;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.monster.PanelThiefUseCase;
import domain.usecase.monster.RecruitUseCase;
import domain.usecase.monster.RobotKindUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.monster.SoldierUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.projectile.BottleUseCase;
import domain.usecase.projectile.ClawUseCase;
import domain.usecase.projectile.FireballUseCase;
import domain.usecase.projectile.LaserUseCase;
import domain.usecase.projectile.MissileUseCase;
import domain.usecase.projectile.RockUseCase;
import domain.usecase.projectile.StoneUseCase;
import domain.usecase.quest.CollarUseCase;
import domain.usecase.quest.CollaredPetUseCase;
import domain.usecase.scene.ChangingLandmarkUseCase;
import domain.usecase.scene.LandmarkUseCase;
import domain.usecase.vehicle.TruckUseCase;
import domain.usecase.villager.CookUseCase;
import domain.usecase.villager.GunsmithUseCase;
import domain.usecase.villager.OldManUseCase;
import domain.usecase.villager.VillagerUseCase;

/**
 * Every item, NPC and monster can be created without a game window, and
 * every image it names exists in the resources.
 */
class EntitySpritesTest {

    private final SpriteRepository sprites = new SpriteRepository(48);

    static Stream<Function<Surroundings, EntityUseCase>> entities() {
        return Stream.of(FireballUseCase::new, RockUseCase::new, StoneUseCase::new, BottleUseCase::new,
                LaserUseCase::new, MerchantUseCase::new, OldManUseCase::new, GunsmithUseCase::new,
                game -> new VillagerUseCase(game, Neighbour.ELENA), game -> new VillagerUseCase(game, Neighbour.NICO),
                game -> new VillagerUseCase(game, Neighbour.RAMON), game -> new VillagerUseCase(game, Neighbour.ANA),
                game -> new VillagerUseCase(game, Neighbour.BRUNO),
                game -> new VillagerUseCase(game, Neighbour.SAMUEL), game -> new VillagerUseCase(game, Neighbour.LUCIA),
                game -> new VillagerUseCase(game, Neighbour.SARA), game -> new VillagerUseCase(game, Neighbour.IRENE),
                game -> new VillagerUseCase(game, Neighbour.TOMAS), AiCoreUseCase::new, game
                -> new LandmarkUseCase(game, LandmarkKind.PLANE_WRECK),
                game -> new LandmarkUseCase(game, LandmarkKind.SOLAR_ARRAY), game -> new LandmarkUseCase(game,
                LandmarkKind.ARMY_TENT),
                game -> new LandmarkUseCase(game, LandmarkKind.SINKHOLE), game -> new LandmarkUseCase(game,
                LandmarkKind.LAB_LOG),
                game -> new LandmarkUseCase(game, LandmarkKind.LAB_DIARY), game -> new LandmarkUseCase(game,
                LandmarkKind.LAB_CONSOLE),
                game -> new LandmarkUseCase(game, LandmarkKind.LAB_DOOR),
                game -> changed(game, LandmarkKind.PANEL_RACK, false), game -> changed(game, LandmarkKind.PANEL_RACK,
                true),
                game -> changed(game, LandmarkKind.COFFEE_MACHINE, false),
                game -> changed(game, LandmarkKind.COFFEE_MACHINE, true),
                game -> new VillagerUseCase(game, Neighbour.ROGELIO),
                game -> new PetUseCase(game, PetKind.DOG), game -> new PetUseCase(game, PetKind.CAT),
                game -> new PetUseCase(game, PetKind.COW), game -> new PetUseCase(game, PetKind.SHEEP),
                game -> new ClawUseCase(game, GameText.ROBOT_SAPPER, 1), MissileUseCase::new, CookUseCase::new,
                GreenSlimeUseCase::new, ZombieUseCase::new, RobotUseCase::new, BanditUseCase::new, SoldierUseCase::new,
                RecruitUseCase::new,
                game -> new PanelThiefUseCase(game, List.of(new GridPoint(1, 1), new GridPoint(9, 9))));
    }

    private static EntityUseCase changed(Surroundings game, LandmarkKind kind, boolean isChanged) {
        EntityUseCase thing = new ChangingLandmarkUseCase(game, kind, Errand.NONE, () -> isChanged);
        thing.setAction();
        return thing;
    }

    @ParameterizedTest
    @EnumSource(CollarUseCase.class)
    void everyAnimalWithACollarHasItsPictures(CollarUseCase who) {
        EntityUseCase animal = new CollaredPetUseCase(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))),
                who);

        assertTrue(animal.walkSprites().all().iterator().next().name().matches("animal/(cat_|puppy|wolf_collar).*"));
        animal.walkSprites().all().forEach(this::assertExists);
    }

    @ParameterizedTest
    @MethodSource("entities")
    void everySpriteOfTheEntityExists(Function<Surroundings, EntityUseCase> create) {
        EntityUseCase entityUseCase = create.apply(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))));

        entityUseCase.walkSprites().all().forEach(this::assertExists);
    }

    @Test
    void theSoldierHasPicturesOfAimingInEveryDirection() {
        SpriteSetUseCase aiming = SpriteSetUseCase.swinging("monster/soldier_aim", 2);

        assertEquals(8, aiming.all().size());
        aiming.all().forEach(this::assertExists);
    }

    @ParameterizedTest
    @EnumSource(RobotKindUseCase.class)
    void everyRobotHasItsPicturesInEachOfItsLives(RobotKindUseCase kind) {
        RobotUseCase robotUseCase = kind.build(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))));
        String name = robotUseCase.walkSprites().all().iterator().next().name().replaceAll("_(up|down|left|right)_.*",
                "");

        Stream.of("", "_ally", "_lit").forEach(life -> SpriteSetUseCase.striding(name + life, 8).all()
                .forEach(this::assertExists));
        Stream.of("_fallen", "_ally_fallen").forEach(life -> assertExists(Sprite.tile(name + life)));
    }

    @ParameterizedTest
    @EnumSource(LandmarkKind.class)
    void everyLandmarkHasItsPicture(LandmarkKind kind) {
        new LandmarkUseCase(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))), kind).walkSprites().all()
                .forEach(this::assertExists);
    }

    @Test
    void theTruckHasPicturesOfBeingDrivenAlsoOnTheBends() {
        TruckUseCase truckUseCase = new TruckUseCase(FakePorts.game(new GameDimensions(48, new GridSize(20, 12))));

        assertEquals(24, truckUseCase.drivenPictures().size());
        truckUseCase.drivenPictures().forEach(this::assertExists);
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
        Stream.of("hollow", "fire", "blast", "shock").forEach(kind -> SpriteSetUseCase.walking("projectile/bullet_"
                + kind).all()
                .forEach(this::assertExists));
        assertExists(Sprite.tile("effect/vomit"));
        SpriteSetUseCase.striding("monster/thief_loot", 8).all().forEach(this::assertExists);
        SpriteSetUseCase.walking("projectile/beam").all().forEach(this::assertExists);
        SpriteSetUseCase.striding("monster/robot_ally", 8).all().forEach(this::assertExists);
        SpriteSetUseCase.striding("monster/robot_lit", 8).all().forEach(this::assertExists);
        Stream.of(1, 2, 3, 4).forEach(number -> assertExists(new Sprite("effect/explosion_" + number, 3, 3)));
    }

    @ParameterizedTest
    @ValueSource(strings = { "attack", "axe", "pick", "saw", "pistol", "mgun", "shotgun", "laser" })
    void thePlayerHasPicturesWithEveryWeapon(String weapon) {
        SpriteSetUseCase.swinging("player/boy_" + weapon, 2).all().forEach(this::assertExists);
    }

    // Every mix of lost parts: bit 0 the legs, 1 and 2 the arms, 3 the head
    private static void maim(EntityUseCase whole, int lost) {
        List<ImpactUseCase> hits = List.of(new ImpactUseCase(Direction.RIGHT, -48, 20, Edge.CUTTING),
                new ImpactUseCase(Direction.UP, 20, 48, Edge.CUTTING),
                new ImpactUseCase(Direction.UP, -20, 48, Edge.CUTTING), new ImpactUseCase(Direction.UP, 0, 48,
                Edge.CUTTING));
        for (int i = 0; i < hits.size(); i++) {
            if ((lost >> i & 1) == 1) {
                whole.struck(hits.get(i), 100);
            }
        }
    }

    private void assertPartsExist(Surroundings game) {
        game.world().particles.stream().filter(SeveredPartUseCase.class::isInstance)
                .forEach(part -> part.walkSprites().all().forEach(this::assertExists));
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15 })
    void theZombieHasPicturesWithoutAnyOfItsParts(int lost) {
        Surroundings game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);

        maim(zombieUseCase, lost);

        assertEquals(Integer.bitCount(lost), Stream.of(BodyPart.values()).filter(part -> !zombieUseCase.has(part))
                .count());
        zombieUseCase.walkSprites().all().forEach(this::assertExists);
        assertPartsExist(game);
    }

    @ParameterizedTest
    @EnumSource(ItemId.class)
    void theImageOfEveryItemExists(ItemId id) {
        assertExists(new ItemCatalogUseCase(new FakePorts.Events()).create(id).image());
    }

    @Test
    void theImagesOfTheLifeAndManaBarsExist() {
        Stream.of(HeartUseCase.FULL, HeartUseCase.HALF, HeartUseCase.BLANK, ManaCrystalUseCase.FULL,
                ManaCrystalUseCase.BLANK).forEach(this::assertExists);
    }

    private void assertExists(Sprite sprite) {
        assertNotNull(assertDoesNotThrow(() -> sprites.image(sprite), sprite.name()));
    }
}
