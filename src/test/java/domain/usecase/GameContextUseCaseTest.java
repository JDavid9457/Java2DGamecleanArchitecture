package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.SavePointUseCase;
import domain.usecase.villager.OldManUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The whole game, built and played in memory: no window, no files, no sound card. */
class GameContextUseCaseTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(
            new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), events);

    @Test
    void thePlayerStartsAtTheStartTileOfTheWorldMap() {
        assertEquals(49 * TILE, game.player().worldX());
        assertEquals(55 * TILE, game.player().worldY());
        assertEquals(0, game.world().currentMap());
    }

    @Test
    void placingTheEntitiesFillsTheWorld() {
        game.placeAllEntities();

        assertInstanceOf(SavePointUseCase.class, game.world().objects[0][0]);
        assertInstanceOf(AxeUseCase.class, game.world().objects[0][1]);
        assertInstanceOf(OldManUseCase.class, game.world().npcs[0][0]);
        assertNotNull(game.world().npcs[1][0]);
        assertTrue(Arrays.stream(game.world().monsters[0]).anyMatch(Objects::nonNull));
    }

    @Test
    void holdingAKeyWalksThePlayer() {
        input.held.add(GameAction.RIGHT);
        int before = game.player().worldX();

        game.updateWorld();

        assertEquals(before + game.player().speed(), game.player().worldX());
    }

    @Test
    void aSolidTileStopsThePlayer() {
        game.tileMap().setSolid(0, true);
        input.held.add(GameAction.RIGHT);
        int before = game.player().worldX();

        game.updateWorld();

        assertEquals(before, game.player().worldX());
    }

    @Test
    void restartingGivesBackTheStartingCoins() {
        int start = game.player().wallet().coins();
        game.player().wallet().spend(100);

        game.restart();

        assertEquals(start, game.player().wallet().coins());
    }

    @Test
    void losingAllLifeEndsTheGame() {
        game.player().life().drain(game.player().life().max());

        game.updateWorld();

        assertTrue(events.gameOver);
    }
}
