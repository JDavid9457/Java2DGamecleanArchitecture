package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;

/** A robot only looks ahead: the player can come up to it from behind. */
class EyesTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Robot robot = new Robot(game);

    private boolean noticesAt(double tiles, Direction facing) {
        robot.moveTo((int) (player.worldX() + tiles * TILE), player.worldY());
        robot.face(facing);
        robot.setAction();
        return robot.isOnGuard();
    }

    @Test
    void itSeesThePlayerAhead() {
        assertTrue(noticesAt(5, Direction.LEFT));
    }

    @Test
    void itDoesNotSeeBehindNorBesideIt() {
        assertFalse(noticesAt(2, Direction.RIGHT));
        assertFalse(noticesAt(2, Direction.UP));
    }

    @Test
    void rightNextToItItHearsThePlayer() {
        assertTrue(noticesAt(1, Direction.RIGHT));
    }

    @Test
    void itDoesNotSeeThroughAWall() {
        int[][] layout = new int[120][120];
        game.tileMap().setSolid(1, true);
        layout[player.worldX() / TILE + 2][player.worldY() / TILE] = 1;
        game.tileMap().setLayout(game.world().currentMap(), layout);

        assertFalse(noticesAt(4, Direction.LEFT));
    }

    @Test
    void oneThatSmellsNoticesThePlayerWhicheverWayItFaces() {
        GreenSlime slime = new GreenSlime(game);
        slime.moveTo(player.worldX() + 3 * TILE, player.worldY());
        slime.face(Direction.RIGHT);

        assertTrue(Eyes.ALL_ROUND.notice(slime));
        assertFalse(Eyes.FORWARD.notice(slime));
    }
}
