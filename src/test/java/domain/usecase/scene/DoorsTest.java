package domain.usecase.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.input.UiStateUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Every house can be entered and left by its door. */
class DoorsTest {

    private static final int TILE = 48;

    private final UiStateUseCase ui = new UiStateUseCase();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage()
                    .thumbnails()),
                    new FakePorts.Input(), new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                    new ResourceTextRepository())),
            ui, new FakePorts.Events());

    private void stepOn(int col, int row) {
        game.player().moveTo(col * TILE, row * TILE);
        ui.changeState(GameState.PLAY);
        game.checkMapEvents();
        for (int i = 0; i < 60 && ui.state() == GameState.TRANSITION; i++) {
            game.eventHandler().updateTransition();
        }
    }

    @ParameterizedTest
    @CsvSource({ "54, 28, 9", "43, 48, 1", "54, 45, 2", "59, 45, 3", "64, 45, 4", "57, 38, 5", "39, 63, 6",
            "35, 67, 7", "43, 67, 8" })
    void inAndOut(int col, int row, int house) {
        TileCatalog.definitions().forEach(tile -> game.tileMap().setSolid(tile.number(), tile.solid()));
        assertFalse(game.tileMap().isSolid(0, col, row));

        stepOn(col, row);

        assertEquals(house, game.world().currentMap());
        int insideCol = game.player().worldX() / TILE;
        int insideRow = game.player().worldY() / TILE;
        assertFalse(game.tileMap().isSolid(house, insideCol, insideRow));
        assertFalse(game.tileMap().isSolid(house, insideCol, insideRow - 1), "there is room to go in");

        stepOn(insideCol, insideRow - 2);
        stepOn(insideCol, insideRow);

        assertEquals(0, game.world().currentMap());
        assertEquals(col, game.player().worldX() / TILE);
        assertFalse(game.tileMap().isSolid(0, col, row + 1), "there is room to go out");
    }

    // In a small room there is only one tile to step back
    @Test
    void oneStepAwayIsEnoughForTheDoorToOpenAgain() {
        stepOn(54, 28);
        assertEquals(9, game.world().currentMap());

        stepOn(4, 7);
        assertEquals(9, game.world().currentMap(), "it does not throw out whoever has just come in");

        stepOn(4, 6);
        stepOn(4, 7);
        assertEquals(0, game.world().currentMap());
    }
}
