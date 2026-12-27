package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Objects;

import domain.model.time.SunShadow;
import domain.usecase.map.TileMap;
import domain.usecase.view.WorldView;

/**
 * The shadows of the trees of the map. The shadow of a tree in the middle of
 * the forest falls on another tree and is not seen, so only those at the edge
 * have one.
 */
public class TreeShadows {

    private static final int TREE = 41;
    private static final String TREE_ALONE = "tree_alone";

    private final WorldView game;
    private final Camera camera;
    private final ShadowPainter shadows;
    // The tree without the grass of its tile
    private final BufferedImage tree;
    // The last shadow painted, and what for: it changes only when the sun moves
    private SunShadow paintedFor;
    private BufferedImage painted;

    /** @throws NullPointerException if game or shadows is null */
    public TreeShadows(WorldView game, ShadowPainter shadows) {
        this.game = Objects.requireNonNull(game, "game");
        this.shadows = Objects.requireNonNull(shadows, "shadows");
        this.camera = new Camera(game);
        int tile = game.dimensions().tileSize();
        this.tree = new ImageLoader().load("/res/tiles/", TREE_ALONE, tile, tile);
    }

    /** Draws them over the ground, and the trees again over them. */
    public void draw(Graphics2D g2) {
        SunShadow sun = shadows.sun();
        if (!sun.isVisible()) {
            return;
        }
        if (!sun.equals(paintedFor)) {
            painted = paint();
            paintedFor = sun;
        }
        int tile = game.dimensions().tileSize();
        forEachAtTheEdge(sun, at -> g2.drawImage(painted, at.x - tile, at.y - tile, null));
        forEachAtTheEdge(sun, at -> g2.drawImage(tree, at.x, at.y, null));
    }

    // One tile more on every side: the shadow does not fit in the tree's own
    private BufferedImage paint() {
        int tile = game.dimensions().tileSize();
        BufferedImage image = new BufferedImage(tile * 3, tile * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        shadows.drawFor(g2, tree, new Point(tile, tile));
        g2.dispose();
        return image;
    }

    private interface Drawing {
        void at(Point screen);
    }

    private void forEachAtTheEdge(SunShadow sun, Drawing drawing) {
        int tile = game.dimensions().tileSize();
        int side = sun.lean() < 0f ? -1 : 1;
        int firstCol = Math.floorDiv(game.player().worldX() - game.player().screenX, tile) - 1;
        int firstRow = Math.floorDiv(game.player().worldY() - game.player().screenY, tile) - 1;
        int lastCol = firstCol + game.dimensions().screen().columns() + 2;
        int lastRow = firstRow + game.dimensions().screen().rows() + 2;
        for (int row = firstRow; row <= lastRow; row++) {
            for (int col = firstCol; col <= lastCol; col++) {
                if (isTree(col, row) && !isTree(col + side, row)) {
                    drawing.at(new Point(camera.toScreenX(col * tile), camera.toScreenY(row * tile)));
                }
            }
        }
    }

    private boolean isTree(int col, int row) {
        TileMap map = game.tileMap();
        int here = game.world().currentMap();
        return map.contains(here, col, row) && map.tileAt(here, col, row) == TREE;
    }
}
