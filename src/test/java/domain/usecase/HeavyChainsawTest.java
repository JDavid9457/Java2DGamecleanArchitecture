package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.Axe;
import domain.usecase.item.Chainsaw;
import domain.usecase.text.GameText;
import domain.usecase.map.BreakableTiles;
import org.junit.jupiter.api.Test;

/** The chainsaw is heavy and gets hot after three trees. */
class HeavyChainsawTest {

    private static final int TILE = 48;
    private static final int COOLING_FRAMES = 5 * 60;

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            FakePorts.ports(), new UiState(), events);
    private final Player player = game.player();
    private final Chainsaw chainsaw = new Chainsaw(game.events());
    private final int col = player.worldX() / TILE;
    private final int row = player.worldY() / TILE;

    private void treeInFront() {
        int[][] layout = new int[120][120];
        layout[col + 1][row] = BreakableTiles.TREE;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        player.face(Direction.RIGHT);
    }

    // Frames one swing takes
    private int swing() {
        player.pressEnter();
        player.update();
        int frames = 1;
        while (player.isAttacking()) {
            player.update();
            frames++;
        }
        return frames;
    }

    private void cutATree() {
        treeInFront();
        swing();
        swing();
    }

    @Test
    void aChainsawSwingIsSlowerThanAnAxeSwing() {
        player.equip(new Axe(game.events()));
        int axe = swing();
        player.equip(chainsaw);

        assertTrue(swing() > axe);
    }

    @Test
    void thePlayerWalksSlowerWithTheChainsaw() {
        int normal = player.speed();
        player.equip(chainsaw);
        assertEquals(normal - 1, player.speed());

        player.equip(new Axe(game.events()));
        assertEquals(normal, player.speed());
    }

    @Test
    void afterThreeTreesItIsTooHotToCut() {
        player.equip(chainsaw);
        cutATree();
        cutATree();
        cutATree();

        assertTrue(chainsaw.isHot());
        assertTrue(events.messages.contains(GameText.CHAINSAW_OVERHEATED.text()));

        treeInFront();
        player.pressEnter();
        player.update();
        assertFalse(player.isAttacking());
        assertTrue(events.messages.contains(GameText.CHAINSAW_HOT.text()));
    }

    @Test
    void afterFiveSecondsItCutsAgainEvenInTheBag() {
        player.equip(chainsaw);
        cutATree();
        cutATree();
        cutATree();
        player.inventory().add(chainsaw);
        player.equip(new Axe(game.events()));

        for (int frame = 0; frame < COOLING_FRAMES; frame++) {
            player.update();
        }

        assertFalse(chainsaw.isHot());
        player.equip(chainsaw);
        treeInFront();
        swing();
        swing();
        assertEquals(BreakableTiles.STUMP, game.tileMap().tileAt(game.world().currentMap(), col + 1, row));
    }
}
