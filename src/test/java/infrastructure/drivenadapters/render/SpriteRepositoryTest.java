package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.Sprite;
import org.junit.jupiter.api.Test;

class SpriteRepositoryTest {

    private static final int TILE = 48;

    private final SpriteRepository sprites = new SpriteRepository(TILE);

    @Test
    void scalesATileSpriteToOneTile() {
        BufferedImage image = sprites.image(Sprite.tile("objects/axe"));
        assertEquals(TILE, image.getWidth());
        assertEquals(TILE, image.getHeight());
    }

    @Test
    void scalesBiggerSpritesToTheirSizeInTiles() {
        BufferedImage image = sprites.image(new Sprite("player/boy_attack_up_1", 1, 2));
        assertEquals(TILE, image.getWidth());
        assertEquals(TILE * 2, image.getHeight());
    }

    @Test
    void readsEachImageOnlyOnce() {
        assertSame(sprites.image(Sprite.tile("objects/key")), sprites.image(Sprite.tile("objects/key")));
    }

    @Test
    void nullMeansNothingToDraw() {
        assertNull(sprites.image(null));
    }

    @Test
    void aMissingImageFailsWithItsPath() {
        TechnicalException error = assertThrows(TechnicalException.class,
                () -> sprites.image(Sprite.tile("objects/does_not_exist")));
        assertEquals(TechnicalErrorMessage.IMAGE_NOT_FOUND, error.error());
        assertEquals("[T001] Image not found: /res/objects/does_not_exist.png", error.getMessage());
    }

    @Test
    void theTileSizeMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new SpriteRepository(0));
    }
}
