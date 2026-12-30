package infrastructure.drivenadapters.ui;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;

import domain.usecase.view.gateway.ScreenView;
import domain.usecase.tile.InteractiveTileUseCase;

import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * The ground of the little map: each tile is a small square of the average
 * colour of its picture; what nobody has seen is dark. It is painted again
 * only when the player changes tile, or now and then.
 */
class MinimapGround {

    /** Pixels of each tile. */
    static final int SCALE = 4;
    // Something seen from afar by a robot, or a tree cut down, takes this long to appear
    private static final int REPAINT_FRAMES = 20;

    private final ScreenView game;
    private final int[] colors;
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
        this.colors = MapColors.tileColors(sprites);
        // One more on each side, for the tiles that are only partly inside
        this.tiles = radius * 2 / SCALE + 3;
        this.picture = new BufferedImage(tiles, tiles, BufferedImage.TYPE_INT_RGB);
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
        for (InteractiveTileUseCase tree : game.world().interactiveTilesHere()) {
            if (tree != null && tree.isDestructible()) {
                paintTree(tree.worldX() / tile, tree.worldY() / tile);
            }
        }
    }

    private int colorAt(int col, int row) {
        boolean seen = game.tileMap().contains(paintedMap, col, row)
                && game.explored().isExplored(paintedMap, col, row);
        return seen ? colors[game.tileMap().tileAt(paintedMap, col, row)] : MapColors.UNSEEN;
    }

    private void paintTree(int col, int row) {
        int dx = col - painted.x;
        int dy = row - painted.y;
        boolean inside = dx >= 0 && dy >= 0 && dx < tiles && dy < tiles;
        if (inside && game.explored().isExplored(paintedMap, col, row)) {
            picture.setRGB(dx, dy, MapColors.DRY_TREE);
        }
    }
}
