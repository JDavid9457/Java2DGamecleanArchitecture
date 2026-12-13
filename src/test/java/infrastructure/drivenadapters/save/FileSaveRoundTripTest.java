package infrastructure.drivenadapters.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.item.ItemCatalog;
import domain.usecase.save.PlayerSave;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.save.WorldSave;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The real game saved to a real file and loaded back. */
class FileSaveRoundTripTest {

    @TempDir
    Path folder;

    @Test
    void aGameSavedToAFileLoadsBack() {
        GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12), new GridSize(50, 50)));
        game.placeAllEntities();
        ItemCatalog catalog = new ItemCatalog(game);
        SaveGameUseCase saves = new SaveGameUseCase(new FileSaveGameRepository(folder), slot -> { },
                List.of(new WorldSave(game, catalog), new PlayerSave(game, catalog)), Clock.systemDefaultZone());
        game.player().setCoins(42);
        game.player().inventory().add(catalog.create(ItemId.RED_POTION));

        saves.save(3);
        game.restart();

        assertTrue(saves.load(3));
        assertEquals(42, game.player().wallet().coins());
        assertEquals(ItemId.RED_POTION, game.player().inventory().get(3).id());
    }
}
