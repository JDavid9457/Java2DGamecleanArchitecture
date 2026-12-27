package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;

import domain.model.game.Sprite;
import domain.usecase.map.TileMap;
import domain.usecase.tile.InteractiveTile;
import domain.usecase.view.ScreenView;
import infrastructure.drivenadapters.render.SpriteRepository;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.render.TileDefinition;

/**
 * The ground of the little map: each tile is a small square of the average
 * colour of its picture; what nobody has seen is dark. It is painted again
 * only when the player changes tile, or now and then.
 */
class MinimapGround {

    /** Pixels of each tile. */
    static final int SCALE = 4;
    private static final String TILE_FOLDER = "tiles/";
    private static final int UNSEEN = new Color(16, 20, 26).getRGB();
    private static final int DRY_TREE = new Color(122, 104, 48).getRGB();
    // Something seen from afar by a robot, or a tree cut down, takes this long to appear
    private static final int REPAINT_FRAMES = 20;

    private final ScreenView game;
    private final int[] colors = new int[TileMap.TILE_KINDS];
    private final int tiles;
    private final BufferedImage picture;
    private Point painted;
    private int paintedMap = -1;
    private int framesLeft;

    /**
     * @param radius of the map, in pixels, &gt;= 1
     */
    MinimapGround(ScreenView game, SpriteRepository sprites, int radius) {
        this.game = game;
        for (TileDefinition tile : TileCatalog.definitions()) {
            colors[tile.number()] = averageOf(sprites.image(Sprite.tile(TILE_FOLDER + tile.image())));
        }
        // One more on each side, for the tiles that are only partly inside
        this.tiles = radius * 2 / SCALE + 3;
        this.picture = new BufferedImage(tiles, tiles, BufferedImage.TYPE_INT_RGB);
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

    /** Draws it with the middle of the player at that point. */
    void draw(Graphics2D g2, Point center) {
        int tile = game.dimensions().tileSize();
        int middleX = game.player().worldX() + tile / 2;
        int middleY = game.player().worldY() + tile / 2;
        Point first = new Point(middleX / tile - tiles / 2, middleY / tile - tiles / 2);
        framesLeft--;
        if (framesLeft <= 0 || paintedMap != game.world().currentMap() || !first.equals(painted)) {
            paint(first);
        }
        int x = center.x + (first.x * tile - middleX) * SCALE / tile;
        int y = center.y + (first.y * tile - middleY) * SCALE / tile;
        g2.drawImage(picture, x, y, tiles * SCALE, tiles * SCALE, null);
    }

    private void paint(Point first) {
        painted = first;
        paintedMap = game.world().currentMap();
        framesLeft = REPAINT_FRAMES;
        for (int dx = 0; dx < tiles; dx++) {
            for (int dy = 0; dy < tiles; dy++) {
                picture.setRGB(dx, dy, colorAt(first.x + dx, first.y + dy));
            }
        }
        int tile = game.dimensions().tileSize();
        for (InteractiveTile tree : game.world().interactiveTilesHere()) {
            if (tree != null && tree.isDestructible()) {
                paintTree(tree.worldX() / tile, tree.worldY() / tile);
            }
        }
    }

    private int colorAt(int col, int row) {
        boolean seen = game.tileMap().contains(paintedMap, col, row)
                && game.explored().isExplored(paintedMap, col, row);
        return seen ? colors[game.tileMap().tileAt(paintedMap, col, row)] : UNSEEN;
    }

    private void paintTree(int col, int row) {
        int dx = col - painted.x;
        int dy = row - painted.y;
        boolean inside = dx >= 0 && dy >= 0 && dx < tiles && dy < tiles;
        if (inside && game.explored().isExplored(paintedMap, col, row)) {
            picture.setRGB(dx, dy, DRY_TREE);
        }
    }
}
