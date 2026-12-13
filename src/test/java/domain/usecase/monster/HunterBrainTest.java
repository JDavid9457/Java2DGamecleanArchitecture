package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import org.junit.jupiter.api.Test;

class HunterBrainTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final HunterBrain brain = new HunterBrain(new HunterSenses(5, 9), new MonsterBrain() {
        @Override
        public void think(Monster monster) {
            // stands still while idle, so only the chase moves it
        }
    });

    private GreenSlime slimeTilesAway(int cols, int rows) {
        GreenSlime slime = new GreenSlime(game);
        slime.useBrain(brain);
        slime.worldX = game.player().worldX + cols * TILE;
        slime.worldY = game.player().worldY + rows * TILE;
        game.world.monstersHere()[0] = slime;
        return slime;
    }

    private static void frames(Monster monster, int count) {
        for (int frame = 0; frame < count; frame++) {
            monster.update();
        }
    }

    @Test
    void aPlayerFarAwayIsNotNoticed() {
        GreenSlime slime = slimeTilesAway(12, 0);

        frames(slime, 60);

        assertFalse(brain.isChasing());
    }

    @Test
    void aPlayerCloseByIsChased() {
        GreenSlime slime = slimeTilesAway(-3, 3);
        double before = slime.tilesToPlayer();

        frames(slime, 60);

        assertTrue(brain.isChasing());
        assertTrue(slime.tilesToPlayer() < before - 0.5, "it should get closer");
    }

    // A wall between them: it walks around it instead of pushing against it
    @Test
    void itGoesAroundAWall() {
        int[][] layout = new int[120][120];
        int wallCol = game.player().worldX / TILE + 2;
        int playerRow = game.player().worldY / TILE;
        for (int row = playerRow - 3; row <= playerRow + 3; row++) {
            layout[wallCol][row] = 1;
        }
        game.tileMap.setLayout(game.world.currentMap(), layout);
        game.tileMap.setSolid(1, true);
        GreenSlime slime = slimeTilesAway(4, 0);

        frames(slime, 900);

        assertTrue(slime.tilesToPlayer() < 1.6, "it should reach the player, but is " + slime.tilesToPlayer());
    }

    @Test
    void itGivesUpWhenThePlayerGetsFarEnough() {
        GreenSlime slime = slimeTilesAway(0, 4);
        frames(slime, 1);

        game.player().worldY -= 8 * TILE; // the player runs away
        frames(slime, 1);

        assertFalse(brain.isChasing());
    }

    @Test
    void betweenSightAndGiveUpItKeepsChasing() {
        GreenSlime slime = slimeTilesAway(0, 4);
        frames(slime, 1);

        game.player().worldY -= 3 * TILE; // 7 tiles: too far to notice, not enough to escape
        frames(slime, 1);

        assertTrue(brain.isChasing());
    }

    @Test
    void hurtingItFromAfarMakesItChase() {
        GreenSlime slime = slimeTilesAway(8, 0);

        slime.damageReaction();

        assertTrue(brain.isChasing());
    }

    @Test
    void sensesMustMakeSense() {
        assertThrows(IllegalArgumentException.class, () -> new HunterSenses(0, 5));
        assertThrows(IllegalArgumentException.class, () -> new HunterSenses(6, 5));
    }
}
