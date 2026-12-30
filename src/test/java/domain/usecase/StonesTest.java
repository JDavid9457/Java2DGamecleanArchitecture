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
import domain.model.save.SaveSection;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.Pickaxe;
import domain.usecase.map.BreakableTiles;
import domain.usecase.monster.GreenSlime;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.save.PlayerSave;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Broken rocks give small stones; G throws one at a time, and it knocks out instead of hurting. */
class StonesTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), new FakePorts.Events());
    private final Player player = game.player();

    private void readyToThrow() {
        for (int frame = 0; frame < Entity.SHOT_COOLDOWN_FRAMES; frame++) {
            player.update();
        }
    }

    @Test
    void breakingARockGivesThreeStones() {
        int[][] layout = new int[120][120];
        layout[player.worldX() / TILE + 1][player.worldY() / TILE] = BreakableTiles.ROCK_ON_GRASS;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        player.equip(new Pickaxe(game.events()));
        player.face(Direction.RIGHT);

        for (int n = 0; n < 3; n++) {
            player.pressEnter();
            player.update();
            while (player.isAttacking()) {
                player.update();
            }
        }

        assertEquals(3, player.belongings().stones());
    }

    @Test
    void gThrowsOneStone() {
        player.belongings().addStones(2);
        readyToThrow();

        input.held.add(GameAction.THROW);
        player.update();

        assertEquals(1, player.belongings().stones());
        assertTrue(game.world().projectilesHere()[0] != null && game.world().projectilesHere()[0].isAlive());
    }

    @Test
    void withoutStonesNothingIsThrown() {
        readyToThrow();

        input.held.add(GameAction.THROW);
        player.update();

        assertEquals(0, player.belongings().stones());
        assertEquals(null, game.world().projectilesHere()[0]);
    }

    @Test
    void aThrownStoneKnocksAMonsterOutWithoutHurtingIt() {
        GreenSlime slime = new GreenSlime(game);
        slime.moveTo(player.worldX() + 2 * TILE, player.worldY());
        game.world().monstersHere()[0] = slime;
        player.face(Direction.RIGHT);
        player.belongings().addStones(1);
        readyToThrow();
        int life = slime.life().current();
        input.held.add(GameAction.THROW);
        player.update();
        Entity thrown = game.world().projectilesHere()[0];

        for (int frame = 0; frame < 20 && thrown.isAlive(); frame++) {
            thrown.update();
        }

        assertFalse(thrown.isAlive());
        assertTrue(slime.isStunned());
        assertEquals(life, slime.life().current());
    }

    @Test
    void ninetyNineAtMost() {
        player.belongings().addStones(80);
        player.belongings().addStones(80);

        assertEquals(99, player.belongings().stones());
        assertThrows(IllegalArgumentException.class, () -> player.belongings().useStones(100));
        assertThrows(IllegalArgumentException.class, () -> player.belongings().addStones(-1));
    }

    @Test
    void stonesAreSavedAndANewGameHasNone() {
        player.belongings().addStones(7);
        PlayerSave save = new PlayerSave(game, new ItemCatalog(game.events()));
        SaveSection saved = new SaveSection();
        save.writeTo(saved);

        game.restart();
        assertEquals(0, player.belongings().stones());

        save.readFrom(saved);
        assertEquals(7, player.belongings().stones());
    }
}
