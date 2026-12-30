package domain.usecase.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.Placement;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.world.WorldUseCase;

class AssetSetterUseCaseTest {

    private static final int TILE = 48;
    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));

    @Test
    void everythingIsPlacedInTheTileItsContentFileSays() {
        game.placeAllEntities();

        ItemUseCase axe = game.world().objects[0][1];
        assertEquals(ItemId.AXE, axe.id());
        assertEquals(63 * TILE, axe.worldX());
        assertEquals(55 * TILE, axe.worldY());
        assertEquals(20 * TILE, game.world().monsters[0][2].worldY());
        assertEquals(12 * TILE, game.world().npcs[1][0].worldX());
    }

    // Loot dropped by monsters is not part of a new game
    @Test
    void placingAgainEmptiesWhatWasThere() {
        game.placeAllEntities();
        game.world().objects[0][WorldUseCase.MAX_OBJECTS - 1] = new ItemCatalogUseCase(game.events())
                .create(ItemId.BRONZE_COIN);

        game.assetSetter().placeObjects();

        assertNull(game.world().objects[0][WorldUseCase.MAX_OBJECTS - 1]);
    }

    @Test
    void anUnknownNameIsAnErrorOfTheMap() {
        EntityCatalogUseCase catalog = new EntityCatalogUseCase(game);
        List<Placement> wrong = List.of(new Placement(Placement.Kind.NPC, "DRAGON", 1, 1),
                new Placement(Placement.Kind.ITEM, "JETPACK", 1, 1));

        for (Placement placement : wrong) {
            TechnicalException error = assertThrows(TechnicalException.class, () -> catalog.create(placement));
            assertEquals(TechnicalErrorMessage.MAP_INVALID, error.error());
        }
    }
}
