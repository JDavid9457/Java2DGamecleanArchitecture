package domain.usecase.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.TileLocation;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.model.text.StoryText;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.item.SolarPanelUseCase;
import domain.usecase.monster.CampGuardUseCase;
import domain.usecase.monster.RecruitUseCase;
import domain.usecase.monster.SoldierUseCase;
import domain.usecase.save.QuestSaveUseCase;
import domain.usecase.world.WorldUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** A gun from a soldier, and a solar panel from their camp. */
class SolarPanelUseCaseTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();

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
        game.world().goToMap(WORLD);
    }

    private QuestStep step() {
        return game.quests().step().orElseThrow();
    }

    private String says(int map, StoryText name) {
        Stream.of(game.world().npcs[map]).filter(npc -> npc != null
                && npc.name().equals(name.text())).findFirst().orElseThrow().speak();
        return events.dialogues.getLast();
    }

    private String panelsSay() {
        return says(WORLD, StoryText.SOLAR_ARRAY);
    }

    private String rogelioSays() {
        return says(GameMap.ROGELIO_REFUGE.ordinal(), StoryText.ROGELIO);
    }

    private long panels() {
        return playerUseCase.inventory().items().stream().filter(SolarPanelUseCase.class::isInstance).count();
    }

    private void removeMonsters() {
        Arrays.fill(game.world().monsters[WORLD], null);
    }

    private Stream<EntityUseCase> soldiers() {
        return Stream.of(game.world().monsters[WORLD]).filter(SoldierUseCase.class::isInstance);
    }

    @Test
    void whileThePlayerIsAfterAGunEverySoldierLeavesItsOwnAndSomeBullets() {
        Arrays.fill(game.world().objects[WORLD], null);
        game.quests().goTo(QuestStep.TAKE_GUN);

        SoldierUseCase soldierUseCase = (SoldierUseCase) soldiers().findFirst().orElseThrow();
        soldierUseCase.dropLoot();
        soldierUseCase.startDying();
        for (int frame = 0; frame < 30; frame++) {
            soldierUseCase.updateDying();
        }

        assertTrue(Stream.of(game.world().objects[WORLD]).anyMatch(GunUseCase.class::isInstance));
        assertTrue(Stream.of(game.world().objects[WORLD])
                .anyMatch(itemUseCase -> itemUseCase != null && itemUseCase.id() == ItemId.AMMO_BOX));
    }

    @Test
    void withAGunTheStoryGoesOnToThePanel() {
        game.quests().goTo(QuestStep.TAKE_GUN);
        new StoryUseCase(game).update();
        assertEquals(QuestStep.TAKE_GUN, step());

        playerUseCase.inventory().add(new PistolUseCase(events));
        new StoryUseCase(game).update();

        assertEquals(QuestStep.TAKE_PANEL, step());
        assertEquals(StoryText.PANEL_REMINDER.text(), rogelioSays());
        assertEquals(Optional.of(StoryGuideUseCase.CAMP), game.guide().target());
    }

    @Test
    void itLeadsToTheRecruitAndNotToTheNearestSoldier() {
        game.quests().goTo(QuestStep.TAKE_GUN);
        playerUseCase.moveTo(30 * TILE, 20 * TILE);

        TileLocation target = game.guide().target().orElseThrow();

        assertEquals(StoryGuideUseCase.DESERT_EDGE, target);
    }

    @Test
    void aGunLyingOnTheGroundIsWhereToGo() {
        game.quests().goTo(QuestStep.TAKE_GUN);
        removeMonsters();
        PistolUseCase pistolUseCase = new PistolUseCase(events);
        pistolUseCase.moveTo(60 * TILE, 40 * TILE);
        game.world().addObject(WORLD, pistolUseCase);
        playerUseCase.moveTo(54 * TILE, 29 * TILE);

        new StoryUseCase(game).update();

        assertEquals(Optional.of(new TileLocation(WORLD, 60, 40)), game.guide().target());
        assertEquals(0, soldiers().count(), "nobody else is needed");
    }

    @Test
    void theWorldHasRoomForWhatIsDropped() {
        long lying = Stream.of(game.world().objects[WORLD]).filter(Objects::nonNull).count();

        assertTrue(WorldUseCase.MAX_OBJECTS - lying >= 80, "only " + (WorldUseCase.MAX_OBJECTS - lying)
                + " places left");
    }

    @Test
    void theRecruitFallsSoonAndFiresOneBulletAtATime() {
        RecruitUseCase recruitUseCase = new RecruitUseCase(game);
        assertTrue(recruitUseCase.life().max() < new SoldierUseCase(game).life().max());
        game.world().monsters[WORLD][0] = recruitUseCase;
        for (int frame = 0; frame < SoldierUseCase.BURST * SoldierUseCase.SHOT_FRAMES; frame++) {
            recruitUseCase.aimAtPrey();
        }

        assertEquals(1, Stream.of(game.world().projectiles[WORLD]).filter(Objects::nonNull).count());
    }

    @Test
    void ifTheRecruitIsGoneAnotherComesOutOfSight() {
        game.quests().goTo(QuestStep.TAKE_GUN);
        removeMonsters();
        assertEquals(Optional.empty(), game.guide().target());

        playerUseCase.moveTo(StoryGuideUseCase.DESERT_EDGE.col() * TILE, StoryGuideUseCase.DESERT_EDGE.row() * TILE);
        new StoryUseCase(game).update();
        assertEquals(0, soldiers().count(), "the player would see it appear");

        playerUseCase.moveTo(54 * TILE, 29 * TILE);
        new StoryUseCase(game).update();
        new StoryUseCase(game).update();

        assertEquals(1, soldiers().count());
        assertEquals(Optional.of(StoryGuideUseCase.DESERT_EDGE), game.guide().target());
    }

    @Test
    void aPanelIsTakenOnlyOnceTheGuardsHaveFallen() {
        game.quests().goTo(QuestStep.TAKE_PANEL);
        assertEquals(StoryText.PANEL_GUARDED.text(), panelsSay());
        assertEquals(0, panels());

        removeMonsters();
        assertEquals(StoryText.PANEL_TAKEN.text(), panelsSay());
        assertEquals(1, panels());
        assertEquals(StoryText.BACK_TO_ROGELIO.text(), game.guide().objective().orElseThrow());

        assertTrue(StoryText.SOLAR_ARRAY_DIALOGUES.lines().contains(panelsSay()));
        assertEquals(1, panels(), "one is enough");
    }

    @Test
    void beforeTheStoryAsksForThemThePanelsAreOnlyLookedAt() {
        removeMonsters();
        assertTrue(StoryText.SOLAR_ARRAY_DIALOGUES.lines().contains(panelsSay()));
        assertEquals(0, panels());
    }

    @Test
    void withAFullBagThePanelStaysThere() {
        game.quests().goTo(QuestStep.TAKE_PANEL);
        removeMonsters();
        ItemId[] kinds = ItemId.values();
        for (int i = 0; !playerUseCase.inventory().isFull(); i++) {
            ItemUseCase itemUseCase = new ItemCatalogUseCase(events).create(kinds[i]);
            ItemBagUseCase.store(playerUseCase.inventory(), itemUseCase);
        }

        assertEquals(StoryText.PANEL_NO_ROOM.text(), panelsSay());
        assertEquals(0, panels());
    }

    @Test
    void rogelioRewardsThePanelAndLetsThePlayerKeepIt() {
        game.quests().goTo(QuestStep.TAKE_PANEL);
        playerUseCase.inventory().add(new SolarPanelUseCase(events));

        assertEquals(StoryText.PANEL_THANKS.text(), rogelioSays());

        assertEquals(QuestStep.CARRY_PANEL, step());
        assertEquals(1, panels());
        assertTrue(playerUseCase.inventory().items().stream().anyMatch(itemUseCase -> itemUseCase
                .id() == ItemId.MEDKIT));
        assertEquals(Optional.of(StoryGuideUseCase.LABORATORY_DOOR), game.guide().target());
        assertEquals(StoryText.CARRY_REMINDER.text(), rogelioSays());
    }

    @Test
    void aGameThatFinishedTheOldStoryGoesOnWithTheNewSteps() {
        new QuestSaveUseCase(game.quests()).readFrom(new SaveSection().putString("step", "COMPLETE"));

        assertEquals(QuestStep.TAKE_GUN, step());
    }

    @Test
    void theGuardsNeverStrollFarFromTheirPost() {
        playerUseCase.moveTo(10 * TILE, 60 * TILE);
        EntityUseCase[] guards = Stream.of(game.world().monsters[WORLD]).filter(CampGuardUseCase.class::isInstance)
                .toArray(EntityUseCase[]::new);
        assertEquals(2, guards.length);
        int[][] posts = Stream.of(guards).map(guard -> new int[] { guard.worldX(), guard.worldY() })
                .toArray(int[][]::new);

        boolean moved = false;
        for (int frame = 0; frame < 60 * 60; frame++) {
            for (int i = 0; i < guards.length; i++) {
                guards[i].update();
                double away = Math.hypot((double) guards[i].worldX() - posts[i][0],
                        (double) guards[i].worldY() - posts[i][1]);
                moved |= away > TILE;
                assertTrue(away <= (CampGuardUseCase.STROLL_TILES + 2) * TILE, "it is " + away / TILE + " tiles away");
            }
        }
        assertTrue(moved, "they patrol");
    }

    @Test
    void thePanelsCanBeReached() {
        for (int col = 81; col <= 84; col++) {
            assertFalse(game.tileMap().isSolid(WORLD, col, 41), "column " + col);
        }
    }
}
