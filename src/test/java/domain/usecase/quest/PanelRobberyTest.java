package domain.usecase.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.pathfinding.GridPoint;
import domain.model.quest.QuestStep;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.SolarPanel;
import domain.usecase.monster.HideoutBrain;
import domain.usecase.monster.PanelThief;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.ports.StoragePorts;
import domain.usecase.text.StoryText;
import domain.usecase.world.Refuge;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** On the way to the data center a thief takes the panel, and has to be caught. */
class PanelRobberyTest {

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

    private String rogelioSays() {
        return says(GameMap.ROGELIO_REFUGE.ordinal(), StoryText.ROGELIO);
    }

    private void withPanelAt(int col, int row) {
        Arrays.fill(game.world().monsters[WORLD], null);
        game.quests().goTo(QuestStep.CARRY_PANEL);
        player.inventory().add(new SolarPanel(events));
        player.moveTo(col * TILE, row * TILE);
    }

    private Optional<PanelThief> thief() {
        return Stream.of(game.world().monsters[WORLD]).filter(PanelThief.class::isInstance).map(PanelThief.class::cast)
                .findFirst();
    }

    private boolean hasPanel() {
        return player.inventory().items().stream().anyMatch(item -> item.id() == ItemId.SOLAR_PANEL);
    }

    private boolean isPanelLying() {
        return Stream.of(game.world().objects[WORLD]).anyMatch(item -> item != null && item.id() == ItemId.SOLAR_PANEL);
    }

    private void play(int frames) {
        for (int frame = 0; frame < frames; frame++) {
            new Story(game).update();
            game.world().update();
        }
    }

    // On the main road, north of the town: he comes up it
    private PanelThief robbed() {
        withPanelAt(49, 50);
        for (int frame = 0; frame < 600 && step() == QuestStep.CARRY_PANEL; frame++) {
            play(1);
        }
        assertEquals(QuestStep.CATCH_THIEF, step());
        return thief().orElseThrow();
    }

    private void beat(PanelThief thief) {
        thief.life().drain(thief.life().current());
        thief.startDying();
        play(300);
    }

    @Test
    void farFromTheTownNobodyComes() {
        withPanelAt(54, 30);
        play(120);

        assertEquals(Optional.empty(), thief());
        assertEquals(Optional.of(StoryGuide.LABORATORY_DOOR), game.guide().target());
    }

    @Test
    void withoutThePanelThereIsNothingToSteal() {
        withPanelAt(49, 50);
        player.inventory().remove(player.inventory().get(0));
        play(60);

        assertEquals(Optional.empty(), thief());
        assertEquals(Optional.of(StoryGuide.CAMP), game.guide().target());
        assertEquals(StoryText.objective(QuestStep.TAKE_PANEL), game.guide().objective().orElseThrow());
    }

    @Test
    void heComesOutOfSightAndLooksHarmless() {
        withPanelAt(49, 50);
        new Story(game).update();

        PanelThief thief = thief().orElseThrow();
        assertTrue(thief.senses().tilesToPlayer() >= 11, "it is at " + thief.senses().tilesToPlayer());
        assertFalse(thief.isHostile());
        assertTrue(thief.canBeShot());
    }

    @Test
    void heSnatchesThePanelAndRunsWithIt() {
        PanelThief thief = robbed();

        assertFalse(hasPanel());
        assertTrue(thief.carriesLoot());
        assertTrue(thief.isHostile());
        assertEquals(PanelThief.SPRINT, thief.speed());
        assertTrue(PanelThief.SPRINT > player.speed());
        assertTrue(events.messages.contains(StoryText.PANEL_STOLEN.text()));
        assertEquals(StoryText.THIEF_REMINDER.text(), rogelioSays());
        assertEquals(new PanelRobbery(game).target(), game.guide().target());
    }

    @Test
    void heStealsAtTheVeryGateButNeverGoesIn() {
        withPanelAt(PanelRobbery.GATE.col(), PanelRobbery.GATE.row());
        for (int frame = 0; frame < 600 && step() == QuestStep.CARRY_PANEL; frame++) {
            play(1);
        }
        assertEquals(QuestStep.CATCH_THIEF, step());
    }

    @Test
    void whileThePlayerIsInTheTownHeWaitsOutside() {
        withPanelAt(49, 50);
        new Story(game).update();
        player.moveTo(43 * TILE, 69 * TILE);
        play(600);

        assertTrue(hasPanel());
        thief().ifPresent(thief -> assertFalse(Refuge.TOWN.shelters(WORLD, thief.senses().ownTile())));
    }

    @Test
    void inHisHideoutHeRunsOutOfBreath() {
        PanelThief thief = robbed();
        play(1200);

        assertTrue(PanelRobbery.HIDEOUTS.contains(thief.senses().ownTile()), "he is at " + thief.senses().ownTile());
        assertEquals(PanelThief.TIRED, thief.speed());
        assertTrue(PanelThief.TIRED < player.speed());
    }

    @Test
    void foundInHisHideoutHeLeavesForAnother() {
        PanelThief thief = robbed();
        play(1200);
        GridPoint hideout = thief.senses().ownTile();

        player.moveTo((hideout.col() - 3) * TILE, hideout.row() * TILE);
        play(1500);

        assertFalse(hideout.equals(thief.senses().ownTile()));
        assertTrue(PanelRobbery.HIDEOUTS.contains(thief.senses().ownTile()), "he is at " + thief.senses().ownTile());
    }

    @Test
    void beatenHeDropsThePanelAndPickingItUpEndsTheStep() {
        PanelThief thief = robbed();
        beat(thief);

        assertTrue(isPanelLying());
        assertEquals(Optional.empty(), thief());
        assertEquals(QuestStep.CATCH_THIEF, step());
        assertTrue(game.guide().target().isPresent());

        player.inventory().add(new SolarPanel(events));
        new Story(game).update();

        assertEquals(QuestStep.REACH_VEGA, step());
        assertTrue(events.messages.contains(StoryText.PANEL_SAFE.text()));
    }

    @Test
    void whoeverBeatsHimBeforeTheRobberyKeepsThePanel() {
        withPanelAt(49, 50);
        new Story(game).update();
        beat(thief().orElseThrow());

        assertTrue(hasPanel());
        assertFalse(isPanelLying());
        assertEquals(QuestStep.REACH_VEGA, step());
    }

    @Test
    void whoeverReachesTheLaboratoryWithThePanelKeepsIt() {
        withPanelAt(49, 50);
        game.world().goToMap(GameMap.LABORATORY.ordinal());
        new Story(game).update();
        new Story(game).update();

        assertEquals(QuestStep.REACH_VEGA, step());
        assertTrue(hasPanel());
    }

    @Test
    void ifThePanelIsNowhereTheThiefAppearsWithIt() {
        withPanelAt(54, 30);
        player.inventory().remove(player.inventory().get(0));
        game.quests().goTo(QuestStep.CATCH_THIEF);
        assertEquals(Optional.empty(), game.guide().target());

        new Story(game).update();
        new Story(game).update();

        assertTrue(thief().orElseThrow().carriesLoot());
        assertTrue(thief().orElseThrow().senses().tilesToPlayer() >= 11);
        assertEquals(1, Stream.of(game.world().monsters[WORLD]).filter(PanelThief.class::isInstance).count());
        assertTrue(game.guide().target().isPresent());
    }

    @Test
    void theNightDoesNotTakeHimAway() {
        assertTrue(new PanelThief(game, PanelRobbery.HIDEOUTS).comesOutAtNight());
    }

    @Test
    void everyPlaceOfHisCanBeReached() {
        Stream.concat(PanelRobbery.HIDEOUTS.stream(), PanelRobbery.AMBUSHES.stream()).forEach(place -> {
            assertFalse(game.tileMap().isSolid(WORLD, place.col(), place.row()), place + " is solid");
            assertFalse(Refuge.ANY.keepsAway(WORLD, place), place + " is in the town");
        });
    }

    @Test
    void heNeedsAnotherHideoutToRunTo() {
        List<GridPoint> one = List.of(new GridPoint(1, 1));

        assertThrows(IllegalArgumentException.class, () -> new HideoutBrain(one));
    }
}
