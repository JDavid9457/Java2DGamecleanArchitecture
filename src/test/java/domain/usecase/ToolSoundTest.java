package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.ChainsawUseCase;
import domain.usecase.map.BreakableTilesUseCase;
import org.junit.jupiter.api.Test;

/** The chainsaw sounds like a chainsaw; the axe, like an axe. */
class ToolSoundTest {

    private static final int TILE = 48;

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            FakePorts.ports(), new UiStateUseCase(), events);
    private final PlayerUseCase playerUseCase = game.player();

    private void swingAtATree() {
        int[][] layout = new int[120][120];
        layout[playerUseCase.worldX() / TILE + 1][playerUseCase.worldY() / TILE] = BreakableTilesUseCase.TREE;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        playerUseCase.face(Direction.RIGHT);
        playerUseCase.pressEnter();
        playerUseCase.update();
        while (playerUseCase.isAttacking()) {
            playerUseCase.update();
        }
    }

    @Test
    void theChainsawRoars() {
        playerUseCase.equip(new ChainsawUseCase(game.events()));

        swingAtATree();

        assertTrue(events.sounds.contains(SoundId.CHAINSAW));
        assertFalse(events.sounds.contains(SoundId.CUT_TREE));
    }

    @Test
    void theAxeChops() {
        playerUseCase.equip(new AxeUseCase(game.events()));

        swingAtATree();

        assertTrue(events.sounds.contains(SoundId.CUT_TREE));
        assertFalse(events.sounds.contains(SoundId.CHAINSAW));
    }
}
