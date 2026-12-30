package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.pathfinding.GridPoint;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.map.TileMapUseCase;

/** Loads real tile images and draws a real game, kept in memory, on an image instead of a window. */
class TileManagerTest {

    private static final int TILE = 48;
    private static final int MAP = 0;
    private static final int COLUMNS = 100;
    private static final int ROWS = 100;
    // Middle of a tile, away from the borders that neighbouring tiles may share
    private static final int INSIDE = TILE / 2;
    private static final int GRASS = 0;
    private static final int WALL = 1;
    private static final List<TileDefinition> TILES = List.of(
            new TileDefinition(GRASS, "grass00", false),
            new TileDefinition(WALL, "wall", true));

    private final ImageLoader images = new ImageLoader();
    private GameContextUseCase game;
    private int playerCol;
    private int playerRow;

    @BeforeEach
    void newGame() {
        game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
        playerCol = game.player().worldX() / TILE;
        playerRow = game.player().worldY() / TILE;
    }

    @Test
    void tellsTheTileMapWhichTilesAreSolid() {
        new TileManager(game, TILES);
        game.tileMap().setLayout(MAP, grassWithWallAt(5, 5));

        assertTrue(game.tileMap().isSolid(MAP, 5, 5));
        assertFalse(game.tileMap().isSolid(MAP, 6, 5));
    }

    @Test
    void aTileNumberThatDoesNotFitInTheTileMapIsRejected() {
        List<TileDefinition> tooBig = List.of(new TileDefinition(TileMapUseCase.TILE_KINDS, "wall", true));

        assertThrows(IllegalArgumentException.class, () -> new TileManager(game, tooBig));
    }

    @Test
    void aMissingTileImageStopsWithItsPath() {
        List<TileDefinition> missing = List.of(new TileDefinition(0, "does_not_exist", false));

        TechnicalException error = assertThrows(TechnicalException.class, () -> new TileManager(game, missing));

        assertEquals(TechnicalErrorMessage.IMAGE_NOT_FOUND, error.error());
    }

    @Test
    void drawsTheImageOfEachTileWhereTheMapSaysIt() {
        TileManager tiles = new TileManager(game, TILES);
        game.tileMap().setLayout(MAP, grassWithWallAt(playerCol, playerRow));
        int wall = pixelOf("wall");
        int grass = pixelOf("grass00");
        assertNotEquals(wall, grass, "the test needs two tiles that look different");

        BufferedImage screen = draw(tiles);

        assertEquals(wall, pixelAtTile(screen, playerCol, playerRow));
        assertEquals(grass, pixelAtTile(screen, playerCol + 1, playerRow));
    }

    @Test
    void paintsTheLastPathFoundOnlyWhenAskedTo() {
        TileManager tiles = new TileManager(game, TILES);
        game.tileMap().setLayout(MAP, new int[COLUMNS][ROWS]);
        List<GridPoint> path = game.pathFinder().findPath(
                new GridPoint(playerCol, playerRow), new GridPoint(playerCol + 2, playerRow));
        assertFalse(path.isEmpty());
        GridPoint step = path.get(0);

        assertEquals(pixelOf("grass00"), pixelAtTile(draw(tiles), step.col(), step.row()));

        tiles.drawPath = true;
        assertNotEquals(pixelOf("grass00"), pixelAtTile(draw(tiles), step.col(), step.row()));
    }

    // Nothing of the last frame (a menu just closed) may stay past the edge of the map
    @Test
    void pastTheEdgeOfTheWorldTheSeaIsDrawnEveryFrame() {
        int sea = 2;
        TileManager tiles = new TileManager(game, List.of(new TileDefinition(GRASS, "grass00", false),
                new TileDefinition(sea, "water00", true, true)));
        game.tileMap().setLayout(MAP, new int[COLUMNS][ROWS]);
        game.player().moveTo((COLUMNS - 1) * TILE, game.player().worldY());
        BufferedImage screen = new BufferedImage(
                game.dimensions().screenWidth(), game.dimensions().screenHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        g2.setColor(java.awt.Color.MAGENTA);
        g2.fillRect(0, 0, screen.getWidth(), screen.getHeight());

        tiles.draw(g2);
        g2.dispose();

        assertEquals(pixelOf("water00"), pixelAtTile(screen, COLUMNS + 3, playerRow));
    }

    private int[][] grassWithWallAt(int col, int row) {
        int[][] layout = new int[COLUMNS][ROWS];
        layout[col][row] = WALL;
        return layout;
    }

    private BufferedImage draw(TileManager tiles) {
        BufferedImage screen = new BufferedImage(
                game.dimensions().screenWidth(), game.dimensions().screenHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        tiles.draw(g2);
        g2.dispose();
        return screen;
    }

    private int pixelAtTile(BufferedImage screen, int col, int row) {
        Camera camera = new Camera(game);
        int x = camera.toScreenX(col * TILE) + INSIDE;
        int y = camera.toScreenY(row * TILE) + INSIDE;
        return rgb(screen.getRGB(x, y));
    }

    private int pixelOf(String image) {
        return rgb(images.load("/res/tiles/", image, TILE, TILE).getRGB(INSIDE, INSIDE));
    }

    // The screen has no alpha channel: compare colours only
    private static int rgb(int argb) {
        return argb & 0xFFFFFF;
    }
}
