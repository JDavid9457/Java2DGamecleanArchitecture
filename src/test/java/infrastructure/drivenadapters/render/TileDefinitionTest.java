package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TileDefinitionTest {

    @Test
    void theNumberCannotBeNegative() {
        assertThrows(IllegalArgumentException.class, () -> new TileDefinition(-1, "wall", true));
    }

    @Test
    void theImageMustBeNamed() {
        assertThrows(NullPointerException.class, () -> new TileDefinition(0, null, true));
        assertThrows(IllegalArgumentException.class, () -> new TileDefinition(0, " ", true));
    }
}
