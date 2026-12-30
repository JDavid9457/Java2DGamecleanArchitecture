package domain.usecase.item;

import domain.model.game.gateway.GameEvents;
import domain.usecase.FakePorts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ItemCatalogUseCaseTest {

    private static final GameEvents EVENTS = new FakePorts.Events();

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final ItemCatalogUseCase catalog = new ItemCatalogUseCase(game.events());

    // A save file says "RED_POTION": loading it must give back a red potion
    @ParameterizedTest
    @EnumSource(ItemId.class)
    void everyIdGivesBackAnItemWithThatId(ItemId id) {
        assertEquals(id, catalog.create(id).id());
    }

    @Test
    void eachCallGivesANewItem() {
        assertNotSame(catalog.create(ItemId.KEY), catalog.create(ItemId.KEY));
    }

    @Test
    void theNamesSavedInTheFilesDoNotChange() {
        // Renaming a constant would break every saved game
        assertEquals(ItemId.RED_POTION, ItemId.valueOf("RED_POTION"));
        assertEquals(ItemId.PHONE, ItemId.valueOf("PHONE"));
        assertEquals(63, ItemId.values().length);
    }

    @Test
    void contractRejectsNulls() {
        assertThrows(NullPointerException.class, () -> new ItemCatalogUseCase(null));
        assertThrows(NullPointerException.class, () -> catalog.create(null));
    }
}
