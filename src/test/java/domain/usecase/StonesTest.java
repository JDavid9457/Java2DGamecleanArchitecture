package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.save.SaveSection;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.PickaxeUseCase;
import domain.usecase.map.BreakableTilesUseCase;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.save.PlayerSaveUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Broken rocks give small stones; G throws one at a time, and it knocks out instead of hurting. */
class StonesTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());
    private final PlayerUseCase playerUseCase = game.player();

    private void readyToThrow() {
        for (int frame = 0; frame < EntityUseCase.SHOT_COOLDOWN_FRAMES; frame++) {
            playerUseCase.update();
        }
    }

    @Test
    void breakingARockGivesThreeStones() {
        int[][] layout = new int[120][120];
        layout[playerUseCase.worldX() / TILE + 1][playerUseCase.worldY() / TILE] = BreakableTilesUseCase.ROCK_ON_GRASS;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        playerUseCase.equip(new PickaxeUseCase(game.events()));
        playerUseCase.face(Direction.RIGHT);

        for (int n = 0; n < 3; n++) {
            playerUseCase.pressEnter();
            playerUseCase.update();
            while (playerUseCase.isAttacking()) {
                playerUseCase.update();
            }
        }

        assertEquals(3, playerUseCase.belongings().stones());
    }

    @Test
    void gThrowsOneStone() {
        playerUseCase.belongings().addStones(2);
        readyToThrow();

        input.held.add(GameAction.THROW);
        playerUseCase.update();

        assertEquals(1, playerUseCase.belongings().stones());
        assertTrue(game.world().projectilesHere()[0] != null && game.world().projectilesHere()[0].isAlive());
    }

    @Test
    void withoutStonesNothingIsThrown() {
        readyToThrow();

        input.held.add(GameAction.THROW);
        playerUseCase.update();

        assertEquals(0, playerUseCase.belongings().stones());
        assertEquals(null, game.world().projectilesHere()[0]);
    }

    @Test
    void aThrownStoneKnocksAMonsterOutWithoutHurtingIt() {
        GreenSlimeUseCase slime = new GreenSlimeUseCase(game);
        slime.moveTo(playerUseCase.worldX() + 2 * TILE, playerUseCase.worldY());
        game.world().monstersHere()[0] = slime;
        playerUseCase.face(Direction.RIGHT);
        playerUseCase.belongings().addStones(1);
        readyToThrow();
        int life = slime.life().current();
        input.held.add(GameAction.THROW);
        playerUseCase.update();
        EntityUseCase thrown = game.world().projectilesHere()[0];

        for (int frame = 0; frame < 20 && thrown.isAlive(); frame++) {
            thrown.update();
        }

        assertFalse(thrown.isAlive());
        assertTrue(slime.isStunned());
        assertEquals(life, slime.life().current());
    }

    @Test
    void ninetyNineAtMost() {
        playerUseCase.belongings().addStones(80);
        playerUseCase.belongings().addStones(80);

        assertEquals(99, playerUseCase.belongings().stones());
        assertThrows(IllegalArgumentException.class, () -> playerUseCase.belongings().useStones(100));
        assertThrows(IllegalArgumentException.class, () -> playerUseCase.belongings().addStones(-1));
    }

    @Test
    void stonesAreSavedAndANewGameHasNone() {
        playerUseCase.belongings().addStones(7);
        PlayerSaveUseCase save = new PlayerSaveUseCase(game, new ItemCatalogUseCase(game.events()));
        SaveSection saved = new SaveSection();
        save.writeTo(saved);

        game.restart();
        assertEquals(0, playerUseCase.belongings().stones());

        save.readFrom(saved);
        assertEquals(7, playerUseCase.belongings().stones());
    }
}
