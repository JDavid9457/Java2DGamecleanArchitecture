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
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.Gun;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.Pistol;
import domain.usecase.item.SolarPanel;
import domain.usecase.monster.CampGuard;
import domain.usecase.monster.Recruit;
import domain.usecase.monster.Soldier;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.ports.StoragePorts;
import domain.usecase.save.QuestSave;
import domain.usecase.text.StoryText;
import domain.usecase.world.World;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** A gun from a soldier, and a solar panel from their camp. */
class SolarPanelTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();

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
        game.world().goToMap(WORLD);
    }

    private QuestStep step() {
        return game.quests().step().orElseThrow();
    }

    private String says(int map, StoryText name) {
        Stream.of(game.world().npcs[map]).filter(npc -> npc != null && npc.name().equals(name.text())).findFirst()
                .orElseThrow().speak();
        return events.dialogues.getLast();
    }

    private String panelsSay() {
        return says(WORLD, StoryText.SOLAR_ARRAY);
    }

    private String rogelioSays() {
        return says(GameMap.ROGELIO_REFUGE.ordinal(), StoryText.ROGELIO);
    }

    private long panels() {
        return player.inventory().items().stream().filter(SolarPanel.class::isInstance).count();
    }

    private void removeMonsters() {
        Arrays.fill(game.world().monsters[WORLD], null);
    }

    private Stream<Entity> soldiers() {
        return Stream.of(game.world().monsters[WORLD]).filter(Soldier.class::isInstance);
    }

    @Test
    void whileThePlayerIsAfterAGunEverySoldierLeavesItsOwnAndSomeBullets() {
        Arrays.fill(game.world().objects[WORLD], null);
        game.quests().goTo(QuestStep.TAKE_GUN);

        Soldier soldier = (Soldier) soldiers().findFirst().orElseThrow();
        soldier.dropLoot();
        soldier.startDying();
        for (int frame = 0; frame < 30; frame++) {
            soldier.updateDying();
        }

        assertTrue(Stream.of(game.world().objects[WORLD]).anyMatch(Gun.class::isInstance));
        assertTrue(Stream.of(game.world().objects[WORLD])
                .anyMatch(item -> item != null && item.id() == ItemId.AMMO_BOX));
    }

    @Test
    void withAGunTheStoryGoesOnToThePanel() {
        game.quests().goTo(QuestStep.TAKE_GUN);
        new Story(game).update();
        assertEquals(QuestStep.TAKE_GUN, step());

        player.inventory().add(new Pistol(events));
        new Story(game).update();

        assertEquals(QuestStep.TAKE_PANEL, step());
        assertEquals(StoryText.PANEL_REMINDER.text(), rogelioSays());
        assertEquals(Optional.of(StoryGuide.CAMP), game.guide().target());
    }

    @Test
    void itLeadsToTheRecruitAndNotToTheNearestSoldier() {
        game.quests().goTo(QuestStep.TAKE_GUN);
        player.moveTo(30 * TILE, 20 * TILE);

        TileLocation target = game.guide().target().orElseThrow();

        assertEquals(StoryGuide.DESERT_EDGE, target);
    }

    @Test
    void aGunLyingOnTheGroundIsWhereToGo() {
        game.quests().goTo(QuestStep.TAKE_GUN);
        removeMonsters();
        Pistol pistol = new Pistol(events);
        pistol.moveTo(60 * TILE, 40 * TILE);
        game.world().addObject(WORLD, pistol);
        player.moveTo(54 * TILE, 29 * TILE);

        new Story(game).update();

        assertEquals(Optional.of(new TileLocation(WORLD, 60, 40)), game.guide().target());
        assertEquals(0, soldiers().count(), "nobody else is needed");
    }

    @Test
    void theWorldHasRoomForWhatIsDropped() {
        long lying = Stream.of(game.world().objects[WORLD]).filter(Objects::nonNull).count();

        assertTrue(World.MAX_OBJECTS - lying >= 80, "only " + (World.MAX_OBJECTS - lying) + " places left");
    }

    @Test
    void theRecruitFallsSoonAndFiresOneBulletAtATime() {
        Recruit recruit = new Recruit(game);
        assertTrue(recruit.life().max() < new Soldier(game).life().max());
        game.world().monsters[WORLD][0] = recruit;
        for (int frame = 0; frame < Soldier.BURST * Soldier.SHOT_FRAMES; frame++) {
            recruit.aimAtPrey();
        }

        assertEquals(1, Stream.of(game.world().projectiles[WORLD]).filter(Objects::nonNull).count());
    }

    @Test
    void ifTheRecruitIsGoneAnotherComesOutOfSight() {
        game.quests().goTo(QuestStep.TAKE_GUN);
        removeMonsters();
        assertEquals(Optional.empty(), game.guide().target());

        player.moveTo(StoryGuide.DESERT_EDGE.col() * TILE, StoryGuide.DESERT_EDGE.row() * TILE);
        new Story(game).update();
        assertEquals(0, soldiers().count(), "the player would see it appear");

        player.moveTo(54 * TILE, 29 * TILE);
        new Story(game).update();
        new Story(game).update();

        assertEquals(1, soldiers().count());
        assertEquals(Optional.of(StoryGuide.DESERT_EDGE), game.guide().target());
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
        for (int i = 0; !player.inventory().isFull(); i++) {
            Item item = new ItemCatalog(events).create(kinds[i]);
            ItemBag.store(player.inventory(), item);
        }

        assertEquals(StoryText.PANEL_NO_ROOM.text(), panelsSay());
        assertEquals(0, panels());
    }

    @Test
    void rogelioRewardsThePanelAndLetsThePlayerKeepIt() {
        game.quests().goTo(QuestStep.TAKE_PANEL);
        player.inventory().add(new SolarPanel(events));

        assertEquals(StoryText.PANEL_THANKS.text(), rogelioSays());

        assertEquals(QuestStep.CARRY_PANEL, step());
        assertEquals(1, panels());
        assertTrue(player.inventory().items().stream().anyMatch(item -> item.id() == ItemId.MEDKIT));
        assertEquals(Optional.of(StoryGuide.LABORATORY_DOOR), game.guide().target());
        assertEquals(StoryText.CARRY_REMINDER.text(), rogelioSays());
    }

    @Test
    void aGameThatFinishedTheOldStoryGoesOnWithTheNewSteps() {
        new QuestSave(game.quests()).readFrom(new SaveSection().putString("step", "COMPLETE"));

        assertEquals(QuestStep.TAKE_GUN, step());
    }

    @Test
    void theGuardsNeverStrollFarFromTheirPost() {
        player.moveTo(10 * TILE, 60 * TILE);
        Entity[] guards = Stream.of(game.world().monsters[WORLD]).filter(CampGuard.class::isInstance)
                .toArray(Entity[]::new);
        assertEquals(2, guards.length);
        int[][] posts = Stream.of(guards).map(guard -> new int[] { guard.worldX(), guard.worldY() }).toArray(int[][]::new);

        boolean moved = false;
        for (int frame = 0; frame < 60 * 60; frame++) {
            for (int i = 0; i < guards.length; i++) {
                guards[i].update();
                double away = Math.hypot((double) guards[i].worldX() - posts[i][0], (double) guards[i].worldY() - posts[i][1]);
                moved |= away > TILE;
                assertTrue(away <= (CampGuard.STROLL_TILES + 2) * TILE, "it is " + away / TILE + " tiles away");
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
