package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Objects;

import domain.usecase.view.gateway.WorldView;
import domain.model.time.SunShadow;
import domain.usecase.map.BreakableTilesUseCase;
import domain.usecase.map.TileMapUseCase;

/**
 * The trees of the map, over the ground: the wind bends them and they cast a
 * shadow. The shadow of a tree in the middle of the forest falls on another
 * tree and is not seen, so only those at the edge have one.
 */
public class TreeRenderer {

    private static final String TILES = "/res/tiles/";
    private static final String TREE_ALONE = "tree_alone";
    private static final String GRASS = "grass00";

    private final WorldView game;
    private final Camera camera;
    private final ShadowPainter shadows;
    private final Sway sway;
    private final int tile;
    // The tree without the grass of its tile, and that grass
    private final BufferedImage tree;
    private final BufferedImage grass;
    // The shadows painted since the sun moved, one for each way the wind bends the tree
    private SunShadow paintedFor = SunShadow.NONE;
    private final BufferedImage[] painted;

    /** @throws NullPointerException if any argument is null */
    public TreeRenderer(WorldView game, ShadowPainter shadows, Sway sway) {
        this.game = Objects.requireNonNull(game, "game");
        this.shadows = Objects.requireNonNull(shadows, "shadows");
        this.sway = Objects.requireNonNull(sway, "sway");
        this.camera = new Camera(game);
        this.tile = game.dimensions().tileSize();
        ImageLoader loader = new ImageLoader();
        this.tree = loader.load(TILES, TREE_ALONE, tile, tile);
        this.grass = loader.load(TILES, GRASS, tile, tile);
        this.painted = new BufferedImage[Sway.margin(tile) * 2 + 1];
    }

    /** Draws first the grass and the shadows of all of them, and then the trees. */
    public void draw(Graphics2D g2) {
        SunShadow sun = shadows.sun();
        if (!sun.equals(paintedFor)) {
            Arrays.fill(painted, null);
            paintedFor = sun;
        }
        int side = sun.lean() < 0f ? -1 : 1;
        forEachTree((col, row, at) -> g2.drawImage(grass, at.x, at.y, null));
        forEachTree((col, row, at) -> {
            if (!isTree(col + side, row)) {
                g2.drawImage(shadow(sway.shiftAt(col, row, tile)), at.x - tile, at.y - tile, null);
            }
        });
        forEachTree((col, row, at) -> g2.drawImage(sway.bend(tree, sway.shiftAt(col, row, tile)),
                at.x - Sway.margin(tile), at.y, null));
    }

    // One tile more on every side: the shadow does not fit in the tree's own
    private BufferedImage shadow(int shift) {
        int index = shift + Sway.margin(tile);
        if (painted[index] == null) {
            BufferedImage image = new BufferedImage(tile * 3, tile * 3, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            shadows.drawFor(g2, sway.bend(tree, shift), new Point(tile - Sway.margin(tile), tile));
            g2.dispose();
            painted[index] = image;
        }
        return painted[index];
    }

    private interface Drawing {
        void at(int col, int row, Point screen);
    }

    // Those on screen, from the farthest to the nearest
    private void forEachTree(Drawing drawing) {
        int firstCol = Math.floorDiv(game.player().worldX() - game.player().screenX, tile) - 1;
        int firstRow = Math.floorDiv(game.player().worldY() - game.player().screenY, tile) - 1;
        int lastCol = firstCol + game.dimensions().screen().columns() + 2;
        int lastRow = firstRow + game.dimensions().screen().rows() + 2;
        for (int row = firstRow; row <= lastRow; row++) {
            for (int col = firstCol; col <= lastCol; col++) {
                if (isTree(col, row)) {
                    drawing.at(col, row, new Point(camera.toScreenX(col * tile), camera.toScreenY(row * tile)));
                }
            }
        }
    }

    private boolean isTree(int col, int row) {
        TileMapUseCase map = game.tileMap();
        int here = game.world().currentMap();
        return map.contains(here, col, row) && map.tileAt(here, col, row) == BreakableTilesUseCase.TREE;
    }
}
