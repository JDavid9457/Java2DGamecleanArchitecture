package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Every item's description fits in its box (in the shop and the character screen), with the game's font. */
class DescriptionFitsTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final InventoryPanel panel = new InventoryPanel(game, new SpriteRepository(48));
    private Graphics2D g2;

    @BeforeEach
    void gameFont() throws Exception {
        g2 = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
        try (InputStream font = getClass().getResourceAsStream("/res/font/x12y16pxMaruMonica.ttf")) {
            g2.setFont(Font.createFont(Font.TRUETYPE_FONT, font));
        }
    }

    @Test
    void everyItemsDescriptionFits() {
        ItemCatalogUseCase catalog = new ItemCatalogUseCase(game.events());
        for (ItemId id : ItemId.values()) {
            ItemUseCase itemUseCase = catalog.create(id);
            if (itemUseCase.description() != null && !itemUseCase.description().isEmpty()) {
                assertTrue(panel.descriptionFits(g2, itemUseCase.description()), id + ": " + itemUseCase.description());
            }
        }
    }

    @Test
    void aFourthLineDoesNotFit() {
        assertFalse(panel.descriptionFits(g2, "[Name]\none\ntwo\nthree"));
    }
}
