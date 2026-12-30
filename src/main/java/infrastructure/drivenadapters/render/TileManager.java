package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import domain.usecase.view.gateway.WorldView;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameMap;
import domain.model.pathfinding.GridPoint;
import domain.usecase.map.TileMapUseCase;

/**
 * Loads the tile images, tells the tile map which tiles are solid and draws
 * the visible part of the current map.
 */
public class TileManager {

    private static final Color PATH_COLOR = new Color(255, 0, 0, 70);
    private static final String TILE_FOLDER = "/res/tiles/";

    private final WorldView game;
    private final Camera camera;
    // Index = tile number in the map files
    private final BufferedImage[] images = new BufferedImage[TileMapUseCase.TILE_KINDS];
    // Beyond the edge of the world map the sea goes on; beyond the edge of a house, darkness
    private BufferedImage sea;
    // Debug aid, off in the game: paints in red the last path an NPC found
    boolean drawPath;

    /**
     * @param game        the map to draw and the tile map to fill, not null
     * @param definitions the tiles of the game, for example {@link TileCatalog#definitions()}; not null
     * @throws TechnicalException        IMAGE_NOT_FOUND or IMAGE_NOT_READABLE if a tile image cannot be loaded
     * @throws IllegalArgumentException if a tile number is not below {@link WorldView#TILE_KINDS}
     */
    public TileManager(WorldView game, List<TileDefinition> definitions) {
        this.game = game;
        this.camera = new Camera(game);
        ImageLoader loader = new ImageLoader();
        int tileSize = game.dimensions().tileSize();
        for (TileDefinition tile : definitions) {
            checkFits(tile);
            images[tile.number()] = loader.load(TILE_FOLDER, tile.image(), tileSize, tileSize);
            game.tileMap().setSolid(tile.number(), tile.solid());
            game.tileMap().setWater(tile.number(), tile.water());
            if (tile.water() && sea == null) {
                sea = images[tile.number()];
            }
        }
    }

    private static void checkFits(TileDefinition tile) {
        if (tile.number() >= TileMapUseCase.TILE_KINDS) {
            throw new IllegalArgumentException(
                    "tile number must be < " + TileMapUseCase.TILE_KINDS + ": " + tile.number());
        }
    }

    // Only the tiles around the player: a big map costs the same as a small one
    // Every pixel is painted again each frame, even past the edge of the map, so nothing of the
    // last frame (a closed menu...) stays on the screen
    public void draw(Graphics2D g2) {
        int map = game.world().currentMap();
        int tile = game.dimensions().tileSize();
        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, game.dimensions().screenWidth(), game.dimensions().screenHeight());
        BufferedImage beyond = map == GameMap.WORLD.ordinal() ? sea : null;
        int firstCol = Math.floorDiv(game.player().worldX() - game.player().screenX, tile) - 1;
        int firstRow = Math.floorDiv(game.player().worldY() - game.player().screenY, tile) - 1;
        int lastCol = firstCol + game.dimensions().screen().columns() + 2;
        int lastRow = firstRow + game.dimensions().screen().rows() + 2;
        for (int col = firstCol; col <= lastCol; col++) {
            for (int row = firstRow; row <= lastRow; row++) {
                BufferedImage image = game.tileMap().contains(map, col, row)
                        ? images[game.tileMap().tileAt(map, col, row)] : beyond;
                if (image != null) {
                    g2.drawImage(image, camera.toScreenX(col * tile), camera.toScreenY(row * tile), null);
                }
            }
        }
        if (drawPath) {
            drawLastPath(g2);
        }
    }

    private void drawLastPath(Graphics2D g2) {
        g2.setColor(PATH_COLOR);
        for (GridPoint point : game.pathFinder().getLastPath()) {
            int screenX = camera.toScreenX(point.col() * game.dimensions().tileSize());
            int screenY = camera.toScreenY(point.row() * game.dimensions().tileSize());
            g2.fillRect(screenX, screenY, game.dimensions().tileSize(), game.dimensions().tileSize());
        }
    }
}
