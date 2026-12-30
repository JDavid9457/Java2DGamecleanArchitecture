package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.villager.Neighbour;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.monster.MonsterUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.villager.VillagerUseCase;

/** Nobody walks on the spot against a tree, nor spins round. */
class WanderingUseCaseTest {

    private static final int TILE = 48;
    private static final int TREE = 41;
    private static final int GRASS = 10;
    private static final int SECOND = 60;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));

    // A meadow shut in by trees, with some more inside
    @BeforeEach
    void aClearing() {
        game.tileMap().setSolid(TREE, true);
        Arrays.stream(game.world().monsters).forEach(map -> Arrays.fill(map, null));
        Arrays.stream(game.world().npcs).forEach(map -> Arrays.fill(map, null));
        for (int col = 20; col < 29; col++) {
            for (int row = 20; row < 29; row++) {
                boolean edge = col == 20 || col == 28 || row == 20 || row == 28;
                boolean tree = col % 3 == 1 && row % 3 == 1;
                game.tileMap().setTile(0, col, row, edge || tree ? TREE : GRASS);
            }
        }
        game.player().moveTo(5 * TILE, 5 * TILE);
    }

    private int turnsIn(EntityUseCase who, int frames) {
        int turns = 0;
        Direction before = who.direction();
        for (int i = 0; i < frames; i++) {
            who.update();
            turns += who.direction() == before ? 0 : 1;
            before = who.direction();
        }
        return turns;
    }

    @RepeatedTest(10)
    void whoeverStrollsAmongTreesDoesNotWalkAgainstThem() {
        VillagerUseCase villagerUseCase = new VillagerUseCase(game, Neighbour.ELENA);
        villagerUseCase.moveTo(24 * TILE, 24 * TILE);
        int stuck = 0;
        int longest = 0;
        for (int i = 0; i < 60 * SECOND; i++) {
            int x = villagerUseCase.worldX();
            int y = villagerUseCase.worldY();
            villagerUseCase.update();
            stuck = x == villagerUseCase.worldX() && y == villagerUseCase.worldY() ? stuck + 1 : 0;
            longest = Math.max(longest, stuck);
        }
        assertTrue(longest <= SECOND, "against a tree for " + longest + " frames");
    }

    @RepeatedTest(5)
    void nobodyTurnsMoreThanTwiceASecondWhenTheyAreShutIn() {
        for (Direction way : Direction.values()) {
            game.tileMap().setTile(0, 24 + way.dx(), 24 + way.dy(), TREE);
        }
        VillagerUseCase villagerUseCase = new VillagerUseCase(game, Neighbour.ELENA);
        villagerUseCase.moveTo(24 * TILE, 24 * TILE);

        assertTrue(turnsIn(villagerUseCase, 10 * SECOND) <= 20);
    }

    // Going diagonally, the longer side of the way changes at every step
    @Test
    void aHunterDoesNotSpinAsItComesDiagonally() {
        MonsterUseCase zombie = new ZombieUseCase(game);
        zombie.moveTo(23 * TILE, 23 * TILE);
        game.player().moveTo(23 * TILE + 46, 23 * TILE + 48);
        zombie.damageReaction();

        assertTrue(turnsIn(zombie, SECOND) <= 4);
    }

    @Test
    void lookingForAWallChangesNothing() {
        VillagerUseCase villagerUseCase = new VillagerUseCase(game, Neighbour.ELENA);
        villagerUseCase.moveTo(21 * TILE, 21 * TILE);
        Direction before = villagerUseCase.direction();

        assertTrue(game.collisionChecker().isWallAhead(villagerUseCase, Direction.LEFT, TILE));
        assertFalse(game.collisionChecker().isWallAhead(villagerUseCase, Direction.RIGHT, 1));

        assertEquals(before, villagerUseCase.direction());
        assertFalse(villagerUseCase.isBlocked());
    }
}
