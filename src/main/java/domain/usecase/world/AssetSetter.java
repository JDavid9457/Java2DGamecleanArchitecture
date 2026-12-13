package domain.usecase.world;

import domain.model.game.GameMap;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Merchant;
import domain.usecase.entity.OldMan;
import domain.usecase.item.Axe;
import domain.usecase.item.BlueShield;
import domain.usecase.item.Item;
import domain.usecase.item.RedPotion;
import domain.usecase.item.SavePoint;
import domain.usecase.monster.GreenSlime;
import domain.usecase.tile.DryTree;

/** Puts the items, characters, monsters and trees in their starting places. */
public class AssetSetter {

    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int INTERIOR = GameMap.INTERIOR.ordinal();

    // Starting tiles, as {col, row}
    private static final int[] AXE_TILE = { 33, 21 };
    private static final int[] BLUE_SHIELD_TILE = { 37, 21 };
    private static final int[] RED_POTION_TILE = { 31, 12 };
    // On the grass next to the road, close to where the player starts
    private static final int[] SAVE_POINT_TILE = { 25, 19 };
    private static final int[] OLD_MAN_TILE = { 21, 21 };
    private static final int[] MERCHANT_TILE = { 12, 7 };
    private static final int[][] GREEN_SLIME_TILES = { { 23, 36 }, { 23, 37 }, { 24, 37 }, { 34, 42 }, { 38, 42 } };
    // Dry trees on the world map that can be cut with the axe
    private static final int[][] DRY_TREE_TILES = {
            { 27, 12 }, { 28, 12 }, { 29, 12 }, { 30, 12 }, { 32, 12 }, { 33, 12 },
            { 18, 40 }, { 17, 40 }, { 16, 40 }, { 15, 40 }, { 14, 40 }, { 13, 40 }, { 12, 40 } };

    private final GameContext game;

    public AssetSetter(GameContext game) {
        this.game = game;
    }

    public void placeObjects() {
        Item[] objects = game.world.objects[WORLD];
        int slot = 0;
        objects[slot++] = at(new Axe(game), AXE_TILE);
        objects[slot++] = at(new BlueShield(game), BLUE_SHIELD_TILE);
        objects[slot++] = at(new RedPotion(game), RED_POTION_TILE);
        objects[slot] = at(new SavePoint(game), SAVE_POINT_TILE);
    }

    public void placeNpcs() {
        game.world.npcs[WORLD][0] = at(new OldMan(game), OLD_MAN_TILE);
        game.world.npcs[INTERIOR][0] = at(new Merchant(game), MERCHANT_TILE);
    }

    public void placeMonsters() {
        Entity[] monsters = game.world.monsters[WORLD];
        for (int i = 0; i < GREEN_SLIME_TILES.length; i++) {
            monsters[i] = at(new GreenSlime(game), GREEN_SLIME_TILES[i]);
        }
    }

    public void placeInteractiveTiles() {
        for (int i = 0; i < DRY_TREE_TILES.length; i++) {
            int[] tile = DRY_TREE_TILES[i];
            game.world.interactiveTiles[WORLD][i] = new DryTree(game, tile[0], tile[1]);
        }
    }

    // Moves the entity to the tile {col, row} and returns it
    private <T extends Entity> T at(T entity, int[] tile) {
        entity.worldX = game.dimensions.tileSize() * tile[0];
        entity.worldY = game.dimensions.tileSize() * tile[1];
        return entity;
    }
}
