package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.Axe;
import domain.usecase.item.Chainsaw;
import domain.usecase.map.BreakableTiles;
import org.junit.jupiter.api.Test;

/** The chainsaw sounds like a chainsaw; the axe, like an axe. */
class ToolSoundTest {

    private static final int TILE = 48;

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            FakePorts.ports(), new UiState(), events);
    private final Player player = game.player();

    private void swingAtATree() {
        int[][] layout = new int[120][120];
        layout[player.worldX / TILE + 1][player.worldY / TILE] = BreakableTiles.TREE;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        player.direction = Direction.RIGHT;
        player.enterPressed = true;
        player.update();
        while (player.attacking) {
            player.update();
        }
    }

    @Test
    void theChainsawRoars() {
        player.equip(new Chainsaw(game.events()));

        swingAtATree();

        assertTrue(events.sounds.contains(SoundId.CHAINSAW));
        assertFalse(events.sounds.contains(SoundId.CUT_TREE));
    }

    @Test
    void theAxeChops() {
        player.equip(new Axe(game.events()));

        swingAtATree();

        assertTrue(events.sounds.contains(SoundId.CUT_TREE));
        assertFalse(events.sounds.contains(SoundId.CHAINSAW));
    }
}
