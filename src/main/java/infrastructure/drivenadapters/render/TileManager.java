package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import domain.model.game.GridSize;
import domain.model.exceptions.TechnicalException;
import domain.model.pathfinding.GridPoint;
import domain.usecase.GameContext;

/**
 * Loads the tile images, tells the tile map which tiles are solid and draws
 * the visible part of the current map.
 */
public class TileManager {

    private static final Color PATH_COLOR = new Color(255, 0, 0, 70);
    private static final String TILE_FOLDER = "/res/tiles/";

    private final GameContext game;
    private final Camera camera;
    // Index = tile number in the map files
    private final BufferedImage[] images = new BufferedImage[GameContext.TILE_KINDS];
    // Debug aid: paints in red the last path an NPC found
    boolean drawPath = true;

    /**
     * @param game        the map to draw and the tile map to fill, not null
     * @param definitions the tiles of the game, for example {@link TileCatalog#definitions()}; not null
     * @throws TechnicalException        IMAGE_NOT_FOUND or IMAGE_NOT_READABLE if a tile image cannot be loaded
     * @throws IllegalArgumentException if a tile number is not below {@link GameContext#TILE_KINDS}
     */
    public TileManager(GameContext game, List<TileDefinition> definitions) {
        this.game = game;
        this.camera = new Camera(game);
        ImageLoader loader = new ImageLoader();
        int tileSize = game.dimensions.tileSize();
        for (TileDefinition tile : definitions) {
            checkFits(tile);
            images[tile.number()] = loader.load(TILE_FOLDER, tile.image(), tileSize, tileSize);
            game.tileMap.setSolid(tile.number(), tile.solid());
            game.tileMap.setWater(tile.number(), tile.water());
        }
    }

    private static void checkFits(TileDefinition tile) {
        if (tile.number() >= GameContext.TILE_KINDS) {
            throw new IllegalArgumentException(
                    "tile number must be < " + GameContext.TILE_KINDS + ": " + tile.number());
        }
    }

    // Only the tiles around the player: a big map costs the same as a small one
    public void draw(Graphics2D g2) {
        int map = game.world.currentMap();
        int tile = game.dimensions.tileSize();
        GridSize size = game.tileMap.size(map);
        int firstCol = Math.max(0, (game.player().worldX - game.player().screenX) / tile - 1);
        int firstRow = Math.max(0, (game.player().worldY - game.player().screenY) / tile - 1);
        int lastCol = Math.min(size.columns() - 1, firstCol + game.dimensions.screen().columns() + 2);
        int lastRow = Math.min(size.rows() - 1, firstRow + game.dimensions.screen().rows() + 2);
        for (int col = firstCol; col <= lastCol; col++) {
            for (int row = firstRow; row <= lastRow; row++) {
                g2.drawImage(images[game.tileMap.tileAt(map, col, row)],
                        camera.toScreenX(col * tile), camera.toScreenY(row * tile), null);
            }
        }
        if (drawPath) {
            drawLastPath(g2);
        }
    }

    private void drawLastPath(Graphics2D g2) {
        g2.setColor(PATH_COLOR);
        for (GridPoint point : game.pathFinder.getLastPath()) {
            int screenX = camera.toScreenX(point.col() * game.dimensions.tileSize());
            int screenY = camera.toScreenY(point.row() * game.dimensions.tileSize());
            g2.fillRect(screenX, screenY, game.dimensions.tileSize(), game.dimensions.tileSize());
        }
    }
}
