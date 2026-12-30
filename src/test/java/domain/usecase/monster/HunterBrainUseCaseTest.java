package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.monster.HunterSenses;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;

class HunterBrainUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final HunterBrainUseCase brain = new HunterBrainUseCase(new HunterSenses(5, 9, 6, 25), new MonsterBrain() {
        @Override
        public void think(MonsterUseCase monsterUseCase) {
            // stands still while idle, so only the chase moves it
        }
    });

    private GreenSlimeUseCase slimeTilesAway(int cols, int rows) {
        GreenSlimeUseCase slime = new GreenSlimeUseCase(game);
        slime.useBrain(brain);
        slime.moveTo(game.player().worldX() + cols * TILE, game.player().worldY() + rows * TILE);
        game.world().monstersHere()[0] = slime;
        return slime;
    }

    private static void frames(MonsterUseCase monsterUseCase, int count) {
        for (int frame = 0; frame < count; frame++) {
            monsterUseCase.update();
        }
    }

    @Test
    void aPlayerFarAwayIsNotNoticed() {
        GreenSlimeUseCase slime = slimeTilesAway(12, 0);

        frames(slime, 60);

        assertFalse(brain.isChasing());
    }

    @Test
    void aPlayerCloseByIsChased() {
        GreenSlimeUseCase slime = slimeTilesAway(-3, 3);
        double before = slime.senses().tilesToPlayer();

        frames(slime, 60);

        assertTrue(brain.isChasing());
        assertTrue(slime.senses().tilesToPlayer() < before - 0.5, "it should get closer");
    }

    // A wall between them: it walks around it instead of pushing against it
    @Test
    void itGoesAroundAWall() {
        int[][] layout = new int[120][120];
        int wallCol = game.player().worldX() / TILE + 2;
        int playerRow = game.player().worldY() / TILE;
        for (int row = playerRow - 3; row <= playerRow + 3; row++) {
            layout[wallCol][row] = 1;
        }
        game.tileMap().setLayout(game.world().currentMap(), layout);
        game.tileMap().setSolid(1, true);
        GreenSlimeUseCase slime = slimeTilesAway(4, 0);

        frames(slime, 900);

        assertTrue(slime.senses().tilesToPlayer() < 1.6, "it should reach the player, but is " + slime.senses()
                .tilesToPlayer());
    }

    @Test
    void itGivesUpWhenThePlayerGetsFarEnough() {
        GreenSlimeUseCase slime = slimeTilesAway(0, 4);
        frames(slime, 1);

        game.player().moveBy(0, -8 * TILE); // the player runs away
        frames(slime, 1);

        assertFalse(brain.isChasing());
    }

    @Test
    void betweenSightAndGiveUpItKeepsChasing() {
        GreenSlimeUseCase slime = slimeTilesAway(0, 4);
        frames(slime, 1);

        game.player().moveBy(0, -3 * TILE); // 7 tiles: too far to notice, not enough to escape
        frames(slime, 1);

        assertTrue(brain.isChasing());
    }

    @Test
    void hurtingItFromAfarMakesItChase() {
        GreenSlimeUseCase slime = slimeTilesAway(8, 0);

        slime.damageReaction();

        assertTrue(brain.isChasing());
    }

    // The rock flies straight: it is thrown only at a player in the same row or column
    @Test
    void aPlayerLinedUpGetsARockThrownAtThem() {
        GreenSlimeUseCase slime = slimeTilesAway(0, -4); // above the player
        frames(slime, MonsterUseCase.SHOT_COOLDOWN_FRAMES + 1);

        assertTrue(slime.projectile().isAlive());
        assertEquals(Direction.DOWN, slime.projectile().direction());
    }

    @Test
    void aPlayerNotLinedUpGetsNoRock() {
        GreenSlimeUseCase slime = slimeTilesAway(3, -3);
        frames(slime, MonsterUseCase.SHOT_COOLDOWN_FRAMES + 1);

        assertFalse(slime.projectile().isAlive());
    }

    @Test
    void noRockIsThrownThroughAWall() {
        int[][] layout = new int[120][120];
        layout[game.player().worldX() / TILE][game.player().worldY() / TILE - 2] = 1;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        game.tileMap().setSolid(1, true);
        GreenSlimeUseCase slime = slimeTilesAway(0, -4);

        frames(slime, MonsterUseCase.SHOT_COOLDOWN_FRAMES + 1);

        assertFalse(slime.projectile().isAlive());
    }

    @Test
    void aPlayerOutOfRangeGetsNoRock() {
        GreenSlimeUseCase slime = slimeTilesAway(0, -4);
        frames(slime, 1); // it starts chasing
        game.player().moveBy(0, 4 * TILE); // 8 tiles away, still chased but out of range
        frames(slime, MonsterUseCase.SHOT_COOLDOWN_FRAMES + 1);

        assertTrue(brain.isChasing());
        assertFalse(slime.projectile().isAlive());
    }

    @Test
    void withItsLastLifePointItRunsAway() {
        GreenSlimeUseCase slime = slimeTilesAway(-2, 1);
        slime.life().drain(slime.life().max() - 1);
        double before = slime.senses().tilesToPlayer();

        frames(slime, 60);

        assertFalse(brain.isChasing());
        assertTrue(slime.senses().tilesToPlayer() > before + 0.5, "it should get away");
    }

    @Test
    void runningAwayItGoesAroundAWall() {
        int[][] layout = new int[120][120];
        int playerCol = game.player().worldX() / TILE;
        int playerRow = game.player().worldY() / TILE;
        layout[playerCol + 3][playerRow] = 1; // right behind the slime
        game.tileMap().setLayout(game.world().currentMap(), layout);
        game.tileMap().setSolid(1, true);
        GreenSlimeUseCase slime = slimeTilesAway(2, 0);
        slime.life().drain(slime.life().max() - 1);
        double before = slime.senses().tilesToPlayer();

        frames(slime, 90);

        assertTrue(slime.senses().tilesToPlayer() > before + 0.5, "it should slip past the wall, but is at " + slime
                .senses().tilesToPlayer());
    }

    @Test
    void sensesMustMakeSense() {
        assertThrows(IllegalArgumentException.class, () -> new HunterSenses(0, 5, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new HunterSenses(6, 5, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new HunterSenses(5, 9, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new HunterSenses(5, 9, 6, 101));
    }
}
