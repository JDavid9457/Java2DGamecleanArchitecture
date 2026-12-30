package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.image.BufferedImage;

import domain.model.game.Sprite;
import domain.usecase.map.TileMapUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.render.TileDefinition;

/**
 * Colours shared by the corner minimap and the full explored map, so both
 * show terrain and markers in the same way.
 */
final class MapColors {

    static final Color UNSEEN_COLOR = new Color(16, 20, 26);
    static final int UNSEEN = UNSEEN_COLOR.getRGB();
    static final int DRY_TREE = new Color(122, 104, 48).getRGB();
    static final Color ENEMY = new Color(255, 60, 50);
    static final Color ANIMAL = new Color(196, 142, 84);
    static final Color ALLY = new Color(70, 255, 130);
    static final Color PERSON = Color.white;
    static final Color GOAL = new Color(255, 120, 230);
    static final Color THING = new Color(255, 215, 60);
    static final Color COMPUTER = new Color(90, 220, 255);

    private static final String TILE_FOLDER = "tiles/";

    private MapColors() {
    }

    /** Average colour of each tile picture, indexed by tile number. */
    static int[] tileColors(SpriteRepository sprites) {
        int[] colors = new int[TileMapUseCase.TILE_KINDS];
        for (TileDefinition tile : TileCatalog.definitions()) {
            colors[tile.number()] = averageOf(sprites.image(Sprite.tile(TILE_FOLDER + tile.image())));
        }
        return colors;
    }

    private static int averageOf(BufferedImage image) {
        long red = 0;
        long green = 0;
        long blue = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                Color pixel = new Color(image.getRGB(x, y));
                red += pixel.getRed();
                green += pixel.getGreen();
                blue += pixel.getBlue();
            }
        }
        long pixels = (long) image.getWidth() * image.getHeight();
        return new Color((int) (red / pixels), (int) (green / pixels), (int) (blue / pixels)).getRGB();
    }
}
