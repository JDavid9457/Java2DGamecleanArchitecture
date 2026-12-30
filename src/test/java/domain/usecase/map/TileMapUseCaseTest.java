package domain.usecase.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GridSize;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TileMapUseCaseTest {

    private final TileMapUseCase map = new TileMapUseCase(1, 2);

    @BeforeEach
    void threeByTwo() {
        map.setLayout(0, new int[3][2]);
    }

    @Test
    void readsTheLayoutItWasGiven() {
        map.setLayout(0, new int[][] { { 0, 1 }, { 1, 0 }, { 0, 0 } });
        assertEquals(1, map.tileAt(0, 0, 1));
        assertEquals(1, map.tileAt(0, 1, 0));
    }

    @Test
    void onlySolidTileNumbersBlock() {
        map.setLayout(0, new int[][] { { 0, 1 }, { 0, 0 }, { 0, 0 } });
        map.setSolid(1, true);
        assertTrue(map.isSolid(0, 0, 1));
        assertFalse(map.isSolid(0, 0, 0));
    }

    @Test
    void outsideTheMapIsSolid() {
        assertTrue(map.isSolid(0, -1, 0));
        assertTrue(map.isSolid(0, 3, 0));
        assertTrue(map.isSolid(0, 0, 2));
    }

    @Test
    void theLayoutIsCopied() {
        int[][] layout = { { 0, 0 }, { 0, 0 }, { 0, 0 } };
        map.setLayout(0, layout);
        layout[0][0] = 1;
        assertEquals(0, map.tileAt(0, 0, 0));
    }

    @Test
    void eachMapIsAsBigAsItsLayout() {
        TileMapUseCase two = new TileMapUseCase(2, 2);
        two.setLayout(0, new int[100][80]);
        two.setLayout(1, new int[20][15]);

        assertEquals(new GridSize(100, 80), two.size(0));
        assertEquals(new GridSize(20, 15), two.size(1));
        assertTrue(two.isSolid(1, 20, 0));
        assertFalse(two.isSolid(0, 99, 79));
    }

    @Test
    void aLayoutThatIsNotARectangleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> map.setLayout(0, new int[][] { { 0, 0 }, { 0 } }));
        assertThrows(IllegalArgumentException.class, () -> map.setLayout(0, new int[0][0]));
    }
}
