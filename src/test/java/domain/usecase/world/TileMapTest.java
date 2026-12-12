package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GridSize;
import org.junit.jupiter.api.Test;

class TileMapTest {

    private final TileMap map = new TileMap(new GridSize(3, 2), 1, 2);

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
    void aLayoutOfTheWrongSizeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> map.setLayout(0, new int[2][2]));
    }
}
