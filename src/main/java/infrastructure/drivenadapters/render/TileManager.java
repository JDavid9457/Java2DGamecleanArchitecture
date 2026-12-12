package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import javax.imageio.ImageIO;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.pathfinding.GridPoint;
import domain.usecase.GameContext;

/** The tile images and the tile layout of every map; draws the visible part of the current map. */
public class TileManager {

    private static final Color PATH_COLOR = new Color(255, 0, 0, 70);
    private static final int MAX_TILES = GameContext.TILE_KINDS;
    private static final String TILE_FOLDER = "/res/tiles/";
    private static final String IMAGE_EXTENSION = ".png";
    // Series of images: water00, water01 ...
    private static final String NUMBERED_IMAGE = "%s%02d";
    private static final boolean SOLID = true;
    private static final boolean WALKABLE = false;

    /** One kind of tile: the number used for it in the map files, its image and whether it blocks the way. */
    private record TileDefinition(int number, String image, boolean solid) {
    }

    // 0..10 are all grass, so that the tile numbers in the map files have two digits
    private static final int LAST_PLACEHOLDER = 10;
    private static final String PLACEHOLDER_IMAGE = "grass00";
    // water00..water13 are tiles 12..25, road00..road12 are tiles 26..38
    private static final int FIRST_WATER = 12;
    private static final int WATER_IMAGES = 14;
    private static final String WATER = "water";
    private static final int FIRST_ROAD = 26;
    private static final int ROAD_IMAGES = 13;
    private static final String ROAD = "road";
    private static final List<TileDefinition> SINGLE_TILES = List.of(
            new TileDefinition(11, "grass01", WALKABLE),
            new TileDefinition(39, "earth", WALKABLE),
            new TileDefinition(40, "wall", SOLID),
            new TileDefinition(41, "tree", SOLID),
            new TileDefinition(42, "hut", WALKABLE),
            new TileDefinition(43, "floor01", WALKABLE),
            new TileDefinition(44, "table01", SOLID));

    private final GameContext game;
    private final Camera camera;
    private final Tile[] tiles;
    // Debug aid: paints in red the last path an NPC found
    boolean drawPath = true;

    public TileManager(GameContext game) {
        this.game = game;
        this.camera = new Camera(game);
        tiles = new Tile[MAX_TILES];

        loadTileImages();
    }

    // The tile number used in the map files is the index in the tile array
    private void loadTileImages() {
        for (int i = 0; i <= LAST_PLACEHOLDER; i++) {
            loadTile(i, PLACEHOLDER_IMAGE, WALKABLE);
        }
        loadTileSeries(FIRST_WATER, WATER, WATER_IMAGES, SOLID);
        loadTileSeries(FIRST_ROAD, ROAD, ROAD_IMAGES, WALKABLE);
        for (TileDefinition tile : SINGLE_TILES) {
            loadTile(tile.number(), tile.image(), tile.solid());
        }
    }

    // Images named prefix00, prefix01, ... go to consecutive indexes from firstIndex
    private void loadTileSeries(int firstIndex, String prefix, int count, boolean collision) {
        for (int n = 0; n < count; n++) {
            loadTile(firstIndex + n, NUMBERED_IMAGE.formatted(prefix, n), collision);
        }
    }

    public void loadTile(int index, String imageName, boolean collision) {
        String path = TILE_FOLDER + imageName + IMAGE_EXTENSION;
        try (InputStream stream = getClass().getResourceAsStream(path)) {
            if (stream == null) {
                throw new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_FOUND, path);
            }
            tiles[index] = new Tile();
            tiles[index].image = new ImageScaler().scale(ImageIO.read(stream), game.dimensions.tileSize(), game.dimensions.tileSize());
            tiles[index].collision = collision;
            game.tileMap.setSolid(index, collision);
        } catch (IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.IMAGE_NOT_READABLE, path, e);
        }
    }

    public void draw(Graphics2D g2) {
        int map = game.world.currentMap;
        for (int col = 0; col < game.dimensions.world().columns(); col++) {
            for (int row = 0; row < game.dimensions.world().rows(); row++) {
                int worldX = col * game.dimensions.tileSize();
                int worldY = row * game.dimensions.tileSize();
                if (camera.isVisible(worldX, worldY)) {
                    g2.drawImage(tiles[game.tileMap.tileAt(map, col, row)].image, camera.toScreenX(worldX), camera.toScreenY(worldY), null);
                }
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
