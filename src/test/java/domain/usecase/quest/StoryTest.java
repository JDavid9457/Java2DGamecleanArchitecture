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
import domain.model.pathfinding.GridPoint;
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.model.text.Wording;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.Axe;
import domain.usecase.item.BareHands;
import domain.usecase.item.CopperWire;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.NoShield;
import domain.usecase.item.NormalSword;
import domain.usecase.item.WoodShield;
import domain.usecase.monster.Robot;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.ports.StoragePorts;
import domain.usecase.save.PlayerSave;
import domain.usecase.item.ItemCatalog;
import domain.usecase.save.QuestSave;
import domain.usecase.text.StoryText;
import domain.usecase.world.Refuge;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The first act, from the opening scene to what the data center needs. */
class StoryTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int REFUGE = GameMap.ROGELIO_REFUGE.ordinal();

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage().thumbnails()),
                    new FakePorts.Input(), new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), events);
    private final Player player = game.player();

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
        Stream.of(game.world().npcs[map]).filter(npc -> npc != null && npc.name().equals(name)).findFirst()
                .orElseThrow().speak();
    }

    private String rogelioSays() {
        talkTo(REFUGE, StoryText.ROGELIO.text());
        return events.dialogues.getLast();
    }

    private void carry(ItemId id, int amount) {
        for (int i = 0; i < amount; i++) {
            ItemBag.store(player.inventory(), new ItemCatalog(events).create(id));
        }
    }

    private boolean has(ItemId id) {
        return player.inventory().items().stream().anyMatch(item -> item.id() == id);
    }

    private QuestStep step() {
        return game.quests().step().orElseThrow();
    }

    private long wiresLying() {
        return Stream.of(game.world().objects[WORLD]).filter(CopperWire.class::isInstance).count();
    }

    @Test
    void itBeginsWithTheSceneAndThenThePlayerWakesUpWithNothing() {
        game.beginStory();
        assertEquals(GameState.CUTSCENE, game.ui().state());

        game.cutscene().skip();

        assertEquals(GameState.PLAY, game.ui().state());
        assertEquals(REFUGE, game.world().currentMap());
        assertEquals(6, player.life().current());
        assertEquals(0, player.wallet().coins());
        assertEquals(0, player.inventory().size());
        assertInstanceOf(BareHands.class, player.equipment().weapon());
        assertFalse(game.quests().knowsTheTime());
    }

    @Test
    void withBareHandsThereIsNothingToSwing() {
        player.pressEnter();
        player.update();

        assertFalse(player.isAttacking());
        assertFalse(player.equipment().weapon().canImprove());
    }

    @Test
    void theCanteenIsFilledOnlyInFrontOfTheWater() {
        rogelioSays();
        assertEquals(QuestStep.FILL_CANTEEN, step());
        game.world().goToMap(WORLD);
        player.moveTo(60 * TILE, 27 * TILE);

        player.face(Direction.LEFT);
        player.pressEnter();
        game.checkMapEvents();
        assertEquals(QuestStep.FILL_CANTEEN, step());

        player.face(Direction.RIGHT);
        player.pressEnter();
        game.checkMapEvents();
        assertEquals(QuestStep.BRING_WATER, step());
    }

    @Test
    void theWaterIsPaidWithASwordAndAShieldInHand() {
        game.quests().goTo(QuestStep.BRING_WATER);

        rogelioSays();

        assertInstanceOf(NormalSword.class, player.equipment().weapon());
        assertInstanceOf(WoodShield.class, player.equipment().shield());
        assertEquals(QuestStep.SALVAGE_WIRE, step());
        assertEquals(Supplies.WIRES, wiresLying());
    }

    @Test
    void thereAreAlwaysEnoughWiresToGoOnAndNeverMore() {
        game.quests().goTo(QuestStep.SALVAGE_WIRE);
        rogelioSays();
        rogelioSays();
        assertEquals(Supplies.WIRES, wiresLying());

        Arrays.fill(game.world().objects[WORLD], null);
        carry(ItemId.COPPER_WIRE, 1);
        assertEquals(StoryText.WIRE_REMINDER.text(), rogelioSays());

        assertEquals(Supplies.WIRES - 1L, wiresLying());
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
        assertTrue(player.hasFlashlight(), "the mine is dark");
        assertTrue(has(ItemId.WOOD), "the one left over is kept");

        player.addStones(12);
        assertEquals(StoryText.MINE_REMINDER.text(), rogelioSays());
        carry(ItemId.GOLD_NUGGET, 1);
        rogelioSays();
        assertTrue(has(ItemId.PHONE));
        assertEquals(2, player.pouch().count(Ammo.STONE));
        assertTrue(game.quests().knowsTheTime());
        assertEquals(QuestStep.HACK_ROBOT, step());
    }

    @Test
    void withAFullBagTheToolIsLeftAtTheirFeet() {
        game.quests().goTo(QuestStep.SALVAGE_WIRE);
        carry(ItemId.COPPER_WIRE, 1);
        carry(ItemId.COPPER_WIRE, 3);
        ItemId[] kinds = ItemId.values();
        for (int i = 0; !player.inventory().isFull(); i++) {
            if (kinds[i] != ItemId.AXE && kinds[i] != ItemId.COPPER_WIRE) {
                carry(kinds[i], 1);
            }
        }

        rogelioSays();

        assertFalse(has(ItemId.AXE));
        assertTrue(Stream.of(game.world().objects[REFUGE]).anyMatch(Axe.class::isInstance));
    }

    @Test
    void aHunterRobotComesToTheMeadowAndHackingItGoesOn() {
        game.quests().goTo(QuestStep.HACK_ROBOT);
        new Story(game).update();
        new Story(game).update();
        Robot[] robots = Stream.of(game.world().monsters[WORLD]).filter(Robot.class::isInstance)
                .map(Robot.class::cast).filter(robot -> robot.worldY() / TILE < 40).toArray(Robot[]::new);
        assertEquals(1, robots.length, "only one, however long it takes");

        game.world().goToMap(WORLD);
        robots[0].takeOver();
        new Story(game).update();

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
        assertEquals(QuestStep.COMPLETE, step());
        assertEquals(Optional.empty(), game.guide().objective());
        assertTrue(StoryText.ROGELIO_DIALOGUES.lines().contains(rogelioSays()));
    }

    @Test
    void whoeverFallsDuringTheActWakesUpInTheRefuge() {
        game.world().goToMap(WORLD);
        player.life().drain(6);

        game.retry();

        assertEquals(REFUGE, game.world().currentMap());
        assertEquals(6, player.life().current());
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
        new QuestSave(game.quests()).writeTo(saved);
        game.quests().clear();

        new QuestSave(game.quests()).readFrom(saved);

        assertEquals(step, step());
        assertEquals(step == QuestStep.COMPLETE, game.guide().objective().isEmpty());
    }

    @Test
    void aGameFromBeforeTheStoryGoesOnWithoutIt() {
        new QuestSave(game.quests()).readFrom(new SaveSection());

        assertEquals(Optional.empty(), game.quests().step());
        assertTrue(game.quests().knowsTheTime());
        assertEquals(Optional.empty(), game.guide().target());
    }

    @Test
    void emptyHandsAreStillEmptyAfterLoading() {
        SaveSection saved = new SaveSection();
        PlayerSave save = new PlayerSave(game, new ItemCatalog(events));
        save.writeTo(saved);
        player.equip(new NormalSword(events));
        player.inventory().add(player.equipment().weapon());

        save.readFrom(saved);

        assertInstanceOf(BareHands.class, player.equipment().weapon());
        assertInstanceOf(NoShield.class, player.equipment().shield());
        assertEquals(0, player.inventory().size());
    }

    @Test
    void everyPageOfTheStoryFitsInItsBox() {
        Stream.of(StoryText.WELCOME.text(), StoryText.WATER_REMINDER.text(), StoryText.CANTEEN_FULL.text(), StoryText.WATER_THANKS.text(),
                StoryText.WIRE_REMINDER.text(), StoryText.WIRE_THANKS.text(), StoryText.WOOD_REMINDER.text(), StoryText.WOOD_THANKS.text(),
                StoryText.MINE_REMINDER.text(), StoryText.MINE_THANKS.text(), StoryText.ROBOT_REMINDER.text(),
                StoryText.DATA_CENTER_REMINDER.text(), StoryText.PANELS_PLAN.text(), StoryText.ASSESSMENT.text())
                .flatMap(text -> Stream.of(text.split(Wording.PAGE))).forEach(page -> {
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
        for (Entity npc : game.world().npcs[WORLD]) {
            assertFalse(npc != null && npc.name().equals(StoryText.ROGELIO.text()), "he is in his refuge");
        }
        for (Item item : game.world().objects[REFUGE]) {
            assertTrue(item == null || item.id() == ItemId.LAPTOP);
        }
    }

    @Test
    void nobodyDangerousComesIntoTheClearing() {
        GridPoint door = new GridPoint(54, 29);
        assertTrue(Refuge.ANY.shelters(WORLD, door));
        assertTrue(Refuge.ANY.shelters(REFUGE, new GridPoint(6, 2)));
        assertTrue(Refuge.ANY.isFurtherIn(WORLD, new GridPoint(51, 29), door));
        assertFalse(Refuge.ANY.keepsAway(WORLD, new GridPoint(49, 29)), "the road is not part of it");
        assertTrue(Refuge.ANY.shelters(WORLD, new GridPoint(40, 69)), "the town still is");
        assertFalse(Refuge.TOWN.shelters(WORLD, door));
    }
}
