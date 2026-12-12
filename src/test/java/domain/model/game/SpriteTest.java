package domain.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SpriteTest {

    @Test
    void tileSpritesAreOneByOne() {
        assertEquals(new Sprite("objects/axe", 1, 1), Sprite.tile("objects/axe"));
    }

    @Test
    void invalidSpritesAreRejected() {
        assertThrows(NullPointerException.class, () -> Sprite.tile(null));
        assertThrows(IllegalArgumentException.class, () -> Sprite.tile(" "));
        assertThrows(IllegalArgumentException.class, () -> new Sprite("objects/axe", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Sprite("objects/axe", 1, 0));
    }
}
