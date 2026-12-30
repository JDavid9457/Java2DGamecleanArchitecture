package domain.usecase.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.geometry.Direction;
import domain.model.item.WeaponStat;
import domain.model.pathfinding.GridPoint;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.model.text.StoryText;
import domain.model.text.gateway.WordingRepository;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.BareHandsUseCase;
import domain.usecase.item.CopperWireUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.NoShieldUseCase;
import domain.usecase.item.NormalSwordUseCase;
import domain.usecase.item.WoodShieldUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.save.PlayerSaveUseCase;
import domain.usecase.save.QuestSaveUseCase;
import domain.usecase.world.RefugeUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The first act, from the opening scene to what the data center needs. */
class StoryUseCaseTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int REFUGE = GameMap.ROGELIO_REFUGE.ordinal();

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage()
                    .thumbnails()),
                    new FakePorts.Input(), new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                    new ResourceTextRepository())),
            new UiStateUseCase(), events);
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void aNewGame() {
        TileCatalog.definitions().forEach(tile -> {
            game.tileMap().setSolid(tile.number(), tile.solid());
            game.tileMap().setWater(tile.number(), tile.water());
        });
        game.beginStory();
        game.cutscene().skip();
    }

    private void talkTo(int map, String name) {
        Stream.of(game.world().npcs[map]).filter(npc -> npc != null
                && npc.name().equals(name)).findFirst().orElseThrow().speak();
    }

    private String rogelioSays() {
        talkTo(REFUGE, StoryText.ROGELIO.text());
        return events.dialogues.getLast();
    }

    private void carry(ItemId id, int amount) {
        for (int i = 0; i < amount; i++) {
            ItemBagUseCase.store(playerUseCase.inventory(), new ItemCatalogUseCase(events).create(id));
        }
    }

    private boolean has(ItemId id) {
        return playerUseCase.inventory().items().stream().anyMatch(itemUseCase -> itemUseCase.id() == id);
    }

    private QuestStep step() {
        return game.quests().step().orElseThrow();
    }

    private long wiresLying() {
        return Stream.of(game.world().objects[WORLD]).filter(CopperWireUseCase.class::isInstance).count();
    }

    @Test
    void itBeginsWithTheSceneAndThenThePlayerWakesUpWithNothing() {
        game.beginStory();
        assertEquals(GameState.CUTSCENE, game.ui().state());

        game.cutscene().skip();

        assertEquals(GameState.PLAY, game.ui().state());
        assertEquals(REFUGE, game.world().currentMap());
        assertEquals(6, playerUseCase.life().current());
        assertEquals(0, playerUseCase.wallet().coins());
        assertEquals(0, playerUseCase.inventory().size());
        assertInstanceOf(BareHandsUseCase.class, playerUseCase.equipment().weapon());
        assertFalse(game.quests().knowsTheTime());
    }

    @Test
    void withBareHandsThereIsNothingToSwing() {
        playerUseCase.pressEnter();
        playerUseCase.update();

        assertFalse(playerUseCase.isAttacking());
        assertFalse(playerUseCase.equipment().weapon().hasStat(WeaponStat.DAMAGE));
    }

    @Test
    void theCanteenIsFilledOnlyInFrontOfTheWater() {
        rogelioSays();
        assertEquals(QuestStep.FILL_CANTEEN, step());
        game.world().goToMap(WORLD);
        playerUseCase.moveTo(60 * TILE, 27 * TILE);

        playerUseCase.face(Direction.LEFT);
        playerUseCase.pressEnter();
        game.checkMapEvents();
        assertEquals(QuestStep.FILL_CANTEEN, step());

        playerUseCase.face(Direction.RIGHT);
        playerUseCase.pressEnter();
        game.checkMapEvents();
        assertEquals(QuestStep.BRING_WATER, step());
    }

    @Test
    void theWaterIsPaidWithASwordAndAShieldInHand() {
        game.quests().goTo(QuestStep.BRING_WATER);

        rogelioSays();

        assertInstanceOf(NormalSwordUseCase.class, playerUseCase.equipment().weapon());
        assertInstanceOf(WoodShieldUseCase.class, playerUseCase.equipment().shield());
        assertEquals(QuestStep.SALVAGE_WIRE, step());
        assertEquals(SuppliesUseCase.WIRES, wiresLying());
    }

    @Test
    void thereAreAlwaysEnoughWiresToGoOnAndNeverMore() {
        game.quests().goTo(QuestStep.SALVAGE_WIRE);
        rogelioSays();
        rogelioSays();
        assertEquals(SuppliesUseCase.WIRES, wiresLying());

        Arrays.fill(game.world().objects[WORLD], null);
        carry(ItemId.COPPER_WIRE, 1);
        assertEquals(StoryText.WIRE_REMINDER.text(), rogelioSays());

        assertEquals(SuppliesUseCase.WIRES - 1L, wiresLying());
    }

    @Test
    void eachFavourTakesWhatWasAskedAndPaysWithATool() {
        game.quests().goTo(QuestStep.SALVAGE_WIRE);
        carry(ItemId.COPPER_WIRE, 3);
        rogelioSays();
        assertTrue(has(ItemId.AXE));
        assertFalse(has(ItemId.COPPER_WIRE));

        carry(ItemId.WOOD, 6);
        rogelioSays();
        assertTrue(has(ItemId.PICKAXE));
        assertTrue(playerUseCase.hasFlashlight(), "the mine is dark");
        assertTrue(has(ItemId.WOOD), "the one left over is kept");

        playerUseCase.belongings().addStones(12);
        assertEquals(StoryText.MINE_REMINDER.text(), rogelioSays());
        carry(ItemId.GOLD_NUGGET, 1);
        rogelioSays();
        assertTrue(has(ItemId.PHONE));
        assertEquals(2, playerUseCase.pouch().count(Ammo.STONE));
        assertTrue(game.quests().knowsTheTime());
        assertEquals(QuestStep.HACK_ROBOT, step());
    }

    @Test
    void withAFullBagTheToolIsLeftAtTheirFeet() {
        game.quests().goTo(QuestStep.SALVAGE_WIRE);
        carry(ItemId.COPPER_WIRE, 1);
        carry(ItemId.COPPER_WIRE, 3);
        ItemId[] kinds = ItemId.values();
        for (int i = 0; !playerUseCase.inventory().isFull(); i++) {
            if (kinds[i] != ItemId.AXE && kinds[i] != ItemId.COPPER_WIRE) {
                carry(kinds[i], 1);
            }
        }

        rogelioSays();

        assertFalse(has(ItemId.AXE));
        assertTrue(Stream.of(game.world().objects[REFUGE]).anyMatch(AxeUseCase.class::isInstance));
    }

    @Test
    void aHunterRobotComesToTheMeadowAndHackingItGoesOn() {
        game.quests().goTo(QuestStep.HACK_ROBOT);
        new StoryUseCase(game).update();
        new StoryUseCase(game).update();
        RobotUseCase[] robots = Stream.of(game.world().monsters[WORLD]).filter(RobotUseCase.class::isInstance)
                .map(RobotUseCase.class::cast).filter(robot -> !robot.isOnPatrol() && robot.worldY() / TILE < 40).toArray(RobotUseCase[]::new);
        assertEquals(1, robots.length, "only one, however long it takes");

        game.world().goToMap(WORLD);
        robots[0].takeOver();
        new StoryUseCase(game).update();

        assertEquals(QuestStep.ASSESS_DATA_CENTER, step());
    }

    @Test
    void vegaTellsAnEngineerWhatItNeedsOnce() {
        game.quests().goTo(QuestStep.ASSESS_DATA_CENTER);
        int laboratory = GameMap.LABORATORY.ordinal();

        talkTo(laboratory, "VEGA");
        assertEquals(StoryText.ASSESSMENT.text(), events.dialogues.getLast());
        assertEquals(QuestStep.TELL_ROGELIO, step());

        rogelioSays();
        assertEquals(QuestStep.TAKE_GUN, step());
        assertEquals(StoryText.GUN_REMINDER.text(), rogelioSays());
    }

    @Test
    void whoeverFallsDuringTheActWakesUpInTheRefuge() {
        game.world().goToMap(WORLD);
        playerUseCase.life().drain(6);

        game.retry();

        assertEquals(REFUGE, game.world().currentMap());
        assertEquals(6, playerUseCase.life().current());
        assertEquals(QuestStep.WAKE_UP, step());
    }

    @Test
    void afterTheActTheyWakeUpInTheVillageAsBefore() {
        game.quests().goTo(QuestStep.COMPLETE);

        game.retry();

        assertEquals(WORLD, game.world().currentMap());
    }

    @ParameterizedTest
    @EnumSource(QuestStep.class)
    void everyStepIsSavedAndSaysWhatToDo(QuestStep step) {
        SaveSection saved = new SaveSection();
        game.quests().goTo(step);
        new QuestSaveUseCase(game.quests()).writeTo(saved);
        game.quests().clear();

        new QuestSaveUseCase(game.quests()).readFrom(saved);

        assertEquals(step, step());
        assertEquals(step == QuestStep.COMPLETE, game.guide().objective().isEmpty());
    }

    @Test
    void aGameFromBeforeTheStoryGoesOnWithoutIt() {
        new QuestSaveUseCase(game.quests()).readFrom(new SaveSection());

        assertEquals(Optional.empty(), game.quests().step());
        assertTrue(game.quests().knowsTheTime());
        assertEquals(Optional.empty(), game.guide().target());
    }

    @Test
    void emptyHandsAreStillEmptyAfterLoading() {
        SaveSection saved = new SaveSection();
        PlayerSaveUseCase save = new PlayerSaveUseCase(game, new ItemCatalogUseCase(events));
        save.writeTo(saved);
        playerUseCase.equip(new NormalSwordUseCase(events));
        playerUseCase.inventory().add(playerUseCase.equipment().weapon());

        save.readFrom(saved);

        assertInstanceOf(BareHandsUseCase.class, playerUseCase.equipment().weapon());
        assertInstanceOf(NoShieldUseCase.class, playerUseCase.equipment().shield());
        assertEquals(0, playerUseCase.inventory().size());
    }

    @Test
    void everyPageOfTheStoryFitsInItsBox() {
        Stream.of(StoryText.WELCOME.text(), StoryText.WATER_REMINDER.text(), StoryText.CANTEEN_FULL.text(),
                StoryText.WATER_THANKS.text(),
                StoryText.WIRE_REMINDER.text(), StoryText.WIRE_THANKS.text(), StoryText.WOOD_REMINDER.text(),
                StoryText.WOOD_THANKS.text(),
                StoryText.MINE_REMINDER.text(), StoryText.MINE_THANKS.text(), StoryText.ROBOT_REMINDER.text(),
                StoryText.DATA_CENTER_REMINDER.text(), StoryText.PANELS_PLAN.text(), StoryText.ASSESSMENT.text())
                .flatMap(text -> Stream.of(text.split(WordingRepository.PAGE))).forEach(page -> {
                    assertTrue(page.lines().count() <= 4, page);
                    page.lines().forEach(line -> assertTrue(line.strip().length() <= 46, line));
                });
    }

    @Test
    void theRefugeAndTheWreckCanBeReachedFromTheRoad() {
        game.world().goToMap(WORLD);
        for (int[] tile : new int[][] { { 51, 29 }, { 54, 29 }, { 60, 27 }, { 62, 31 } }) {
            assertFalse(game.tileMap().isSolid(WORLD, tile[0], tile[1]), Arrays.toString(tile));
        }
        for (EntityUseCase npc : game.world().npcs[WORLD]) {
            assertFalse(npc != null && npc.name().equals(StoryText.ROGELIO.text()), "he is in his refuge");
        }
        for (ItemUseCase itemUseCase : game.world().objects[REFUGE]) {
            assertTrue(itemUseCase == null || itemUseCase.id() == ItemId.LAPTOP);
        }
    }

    @Test
    void nobodyDangerousComesIntoTheClearing() {
        GridPoint door = new GridPoint(54, 29);
        assertTrue(RefugeUseCase.ANY.shelters(WORLD, door));
        assertTrue(RefugeUseCase.ANY.shelters(REFUGE, new GridPoint(6, 2)));
        assertTrue(RefugeUseCase.ANY.isFurtherIn(WORLD, new GridPoint(51, 29), door));
        assertFalse(RefugeUseCase.ANY.keepsAway(WORLD, new GridPoint(49, 29)), "the road is not part of it");
        assertTrue(RefugeUseCase.ANY.shelters(WORLD, new GridPoint(40, 69)), "the town still is");
        assertFalse(RefugeUseCase.TOWN.shelters(WORLD, door));
    }
}
