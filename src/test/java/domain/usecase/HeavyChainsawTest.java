package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.text.GameText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.ChainsawUseCase;
import domain.usecase.map.BreakableTilesUseCase;
import org.junit.jupiter.api.Test;

/** The chainsaw is heavy and gets hot after three trees. */
class HeavyChainsawTest {

    private static final int TILE = 48;
    private static final int COOLING_FRAMES = 5 * 60;

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            FakePorts.ports(), new UiStateUseCase(), events);
    private final PlayerUseCase playerUseCase = game.player();
    private final ChainsawUseCase chainsawUseCase = new ChainsawUseCase(game.events());
    private final int col = playerUseCase.worldX() / TILE;
    private final int row = playerUseCase.worldY() / TILE;

    private void treeInFront() {
        int[][] layout = new int[120][120];
        layout[col + 1][row] = BreakableTilesUseCase.TREE;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        playerUseCase.face(Direction.RIGHT);
    }

    // Frames one swing takes
    private int swing() {
        playerUseCase.pressEnter();
        playerUseCase.update();
        int frames = 1;
        while (playerUseCase.isAttacking()) {
            playerUseCase.update();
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
        playerUseCase.equip(new AxeUseCase(game.events()));
        int axe = swing();
        playerUseCase.equip(chainsawUseCase);

        assertTrue(swing() > axe);
    }

    @Test
    void thePlayerWalksSlowerWithTheChainsaw() {
        int normal = playerUseCase.speed();
        playerUseCase.equip(chainsawUseCase);
        assertEquals(normal - 1, playerUseCase.speed());

        playerUseCase.equip(new AxeUseCase(game.events()));
        assertEquals(normal, playerUseCase.speed());
    }

    @Test
    void afterThreeTreesItIsTooHotToCut() {
        playerUseCase.equip(chainsawUseCase);
        cutATree();
        cutATree();
        cutATree();

        assertTrue(chainsawUseCase.isHot());
        assertTrue(events.messages.contains(GameText.CHAINSAW_OVERHEATED.text()));

        treeInFront();
        playerUseCase.pressEnter();
        playerUseCase.update();
        assertFalse(playerUseCase.isAttacking());
        assertTrue(events.messages.contains(GameText.CHAINSAW_HOT.text()));
    }

    @Test
    void afterFiveSecondsItCutsAgainEvenInTheBag() {
        playerUseCase.equip(chainsawUseCase);
        cutATree();
        cutATree();
        cutATree();
        playerUseCase.inventory().add(chainsawUseCase);
        playerUseCase.equip(new AxeUseCase(game.events()));

        for (int frame = 0; frame < COOLING_FRAMES; frame++) {
            playerUseCase.update();
        }

        assertFalse(chainsawUseCase.isHot());
        playerUseCase.equip(chainsawUseCase);
        treeInFront();
        swing();
        swing();
        assertEquals(BreakableTilesUseCase.STUMP, game.tileMap().tileAt(game.world().currentMap(), col + 1, row));
    }
}
