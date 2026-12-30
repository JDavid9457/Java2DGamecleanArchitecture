package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.pathfinding.GridPoint;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.monster.ZombieUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;

/** The little map: dark until it is seen, with a dot for each enemy and robot. */
class MinimapHudTest {

    private static final int TILE = 48;
    // Middle of the circle: 16 pixels of margin and 74 of radius from the corner of a 960x576 picture
    private static final int X = 960 - 90;
    private static final int Y = 576 - 90;
    private static final int UNSEEN = 0xFF10141A;
    private static final int ENEMY = 0xFFFF3C32;
    private static final int ALLY = 0xFF46FF82;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final MinimapHud map = new MinimapHud(game, new SpriteRepository(TILE));

    @BeforeEach
    void aMeadow() {
        game.tileMap().setLayout(0, new int[120][120]);
        game.player().moveTo(50 * TILE, 50 * TILE);
    }

    private int pixel(int tilesRight) {
        BufferedImage picture = new BufferedImage(960, 576, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = picture.createGraphics();
        map.draw(g2);
        g2.dispose();
        return picture.getRGB(X + tilesRight * 4, Y);
    }

    @Test
    void whatNobodyHasSeenIsDark() {
        game.explored().reveal(0, new GridPoint(50, 50), 8);

        assertEquals(UNSEEN, pixel(12));
        assertNotEquals(UNSEEN, pixel(5));
    }

    @Test
    void anEnemyIsShownOnlyWhereItHasBeenSeen() {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(60 * TILE, 50 * TILE);
        game.world().monstersHere()[0] = zombieUseCase;
        assertEquals(UNSEEN, pixel(10));

        game.explored().reveal(0, new GridPoint(50, 50), 12);

        assertEquals(ENEMY, pixel(10));
    }

    @Test
    void thePlayersRobotIsShownOnTheEdgeWhenItIsFar() {
        RobotUseCase robotUseCase = new RobotUseCase(game);
        robotUseCase.moveTo(100 * TILE, 50 * TILE);
        robotUseCase.takeOver();
        game.world().monstersHere()[0] = robotUseCase;

        assertEquals(ALLY, pixel(17));
    }
}
