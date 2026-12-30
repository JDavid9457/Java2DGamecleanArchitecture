package domain.usecase.entity;

import domain.model.entity.ParticleStyle;
import domain.model.game.Material;
import domain.model.map.TileSpot;
import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.usecase.map.BreakableTilesUseCase;
import domain.usecase.tile.InteractiveTileUseCase;

/** What the explosions of the player do to the trees around: they fall at once, and no wood is left to keep. */
final class TreeBlastUseCase {

    private static final int WOOD_CHIPS = 0x41321E;
    // A tree is counted as near by its middle, in pixels: those of the eight tiles around
    private static final int REACH = ExplosionUseCase.REACH;

    private final PlayerSurroundings game;
    private int blasts;

    /** @param game the place, not null */
    TreeBlastUseCase(PlayerSurroundings game) {
        this.game = game;
    }

    /**
     * Fells every tree near, those of the map and the dry ones.
     *
     * @param origin what blows up, right in its middle; not null
     */
    void around(EntityUseCase origin) {
        blasts++;
        int tile = game.dimensions().tileSize();
        int col = Math.floorDiv(origin.worldX() + tile / 2, tile);
        int row = Math.floorDiv(origin.worldY() + tile / 2, tile);
        int around = REACH / tile + 1;
        for (int c = col - around; c <= col + around; c++) {
            for (int r = row - around; r <= row + around; r++) {
                if (isNear(origin, c * tile, r * tile)) {
                    fellTree(c, r);
                }
            }
        }
        fellDryTrees(origin);
    }

    private static boolean isNear(EntityUseCase origin, int x, int y) {
        return Math.hypot((double) x - origin.worldX(), (double) y - origin.worldY()) <= REACH;
    }

    private void fellTree(int col, int row) {
        int map = game.world().currentMap();
        if (!game.tileMap().contains(map, col, row)) {
            return;
        }
        BreakableTilesUseCase.of(game.tileMap().tileAt(map, col, row))
                .filter(what -> what.material() == Material.WOOD)
                .ifPresent(tree -> {
                    // Blasts are numbered below zero: the swings of a tool never are
                    game.tileBreaker().hit(new TileSpot(map, col, row), tree, tree.hits(), -blasts);
                    splinters(col * game.dimensions().tileSize(), row * game.dimensions().tileSize());
                });
    }

    private void fellDryTrees(EntityUseCase origin) {
        InteractiveTileUseCase[] tiles = game.world().interactiveTilesHere();
        for (int i = 0; i < tiles.length; i++) {
            InteractiveTileUseCase tree = tiles[i];
            if (tree != null && tree.isDestructible() && tree.material() == Material.WOOD
                    && isNear(origin, tree.worldX(), tree.worldY())) {
                tiles[i] = tree.getDestroyedForm();
                tree.broken();
                splinters(tree.worldX(), tree.worldY());
            }
        }
    }

    private void splinters(int x, int y) {
        EntityUseCase spot = new EntityUseCase(game) {
            @Override
            public ParticleStyle getParticleStyle() {
                return ParticleStyle.smallSparks(WOOD_CHIPS);
            }
        };
        spot.moveTo(x, y);
        spot.generateParticle(spot, spot);
    }
}
