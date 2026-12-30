package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.pathfinding.GridPoint;
import domain.model.text.Language;
import domain.model.text.Phrasebook;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.monster.ZombieUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The multi-panel explored map: dark until seen, showing ground, markers, weather/time panels and legend. */
class WorldMapScreenTest {

    private static final int TILE = 48;
    private static final int MAP_SIDE = 100;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final WorldMapScreen screen = new WorldMapScreen(game, new SpriteRepository(TILE));
    private Font maruMonica;

    @BeforeEach
    void aWorld() throws Exception {
        game.tileMap().setLayout(0, new int[MAP_SIDE][MAP_SIDE]);
        game.player().moveTo(10 * TILE, 10 * TILE);
        try (InputStream font = getClass().getResourceAsStream("/res/font/x12y16pxMaruMonica.ttf")) {
            maruMonica = Font.createFont(Font.TRUETYPE_FONT, font);
        }
    }

    @AfterEach
    void backToEnglish() {
        Phrasebook.use(new ResourceTextRepository().load(Language.ENGLISH));
    }

    private BufferedImage draw() {
        BufferedImage picture = new BufferedImage(960, 576, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = picture.createGraphics();
        g2.setFont(maruMonica);
        screen.draw(g2);
        g2.dispose();
        return picture;
    }

    private int pixelAtTile(BufferedImage picture, int col, int row) {
        Rectangle area = screen.mapArea(screen.mapFrame(), game.tileMap().size(0));
        int x = area.x + (int) Math.round((col + 0.5) * area.width / MAP_SIDE);
        int y = area.y + (int) Math.round((row + 0.5) * area.height / MAP_SIDE);
        return picture.getRGB(x, y);
    }

    @Test
    void unseenTilesAreDarkAndExploredOnesShowTheirGround() {
        game.explored().reveal(0, new GridPoint(50, 50), 5);

        BufferedImage picture = draw();

        assertEquals(MapColors.UNSEEN, pixelAtTile(picture, 80, 80));
        assertNotEquals(MapColors.UNSEEN, pixelAtTile(picture, 50, 50));
    }

    @Test
    void enemiesAppearOnlyWhenSeen() {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(60 * TILE, 60 * TILE);
        game.world().monstersHere()[0] = zombieUseCase;

        assertEquals(MapColors.UNSEEN, pixelAtTile(draw(), 60, 60));

        game.explored().reveal(0, new GridPoint(60, 60), 2);
        assertEquals(MapColors.ENEMY.getRGB(), pixelAtTile(draw(), 60, 60));
    }

    @Test
    void alliedRobotsAlwaysAppearEvenInUnseenAreas() {
        RobotUseCase robotUseCase = new RobotUseCase(game);
        robotUseCase.moveTo(75 * TILE, 25 * TILE);
        robotUseCase.takeOver();
        game.world().monstersHere()[0] = robotUseCase;

        assertEquals(MapColors.ALLY.getRGB(), pixelAtTile(draw(), 75, 25));
    }

    @Test
    void panelsDoNotOverlapAndStayInsideTheScreen() {
        Rectangle map = screen.mapFrame();
        Rectangle info = screen.infoFrame();
        Rectangle goal = screen.goalFrame();
        Rectangle legend = screen.legendFrame();
        Rectangle bounds = new Rectangle(0, 0, 960, 576);

        assertTrue(bounds.contains(map));
        assertTrue(bounds.contains(info));
        assertTrue(bounds.contains(goal));
        assertTrue(bounds.contains(legend));
        assertFalse(map.intersects(info));
        assertFalse(map.intersects(goal));
        assertFalse(map.intersects(legend));
        assertFalse(info.intersects(goal));
        assertFalse(goal.intersects(legend));
        assertEquals(map.y + map.height, legend.y + legend.height);
    }

    @Test
    void rendersCleanlyWhileRaining() {
        game.weather().startRain(100);

        BufferedImage picture = draw();

        assertNotEquals(0, picture.getRGB(screen.infoFrame().x + 25, screen.infoFrame().y + 70));
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void theLegendFitsInsideThePanel(Language language) {
        Phrasebook.use(new ResourceTextRepository().load(language));
        Graphics2D g2 = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
        g2.setFont(maruMonica);
        try {
            assertTrue(screen.legendFits(g2));
        } finally {
            g2.dispose();
        }
    }
}
