package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.exceptions.BusinessException;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.model.save.SaveSection;
import domain.usecase.entity.Entity;
import domain.usecase.villager.OldMan;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.BottlePack;
import domain.usecase.item.EmptyBottle;
import domain.usecase.item.ItemCatalog;
import domain.usecase.monster.GreenSlime;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.rules.StandardTradeRules;
import domain.usecase.save.PlayerSave;
import domain.usecase.trade.TradeUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Empty bottles: picked up or bought, thrown with B, they make monsters and people dizzy. */
class BottlesTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), new FakePorts.Events());
    private final Player player = game.player();

    // Throws a bottle to the right and lets it fly until it breaks or falls
    private Entity throwRight() {
        player.face(Direction.RIGHT);
        for (int frame = 0; frame < Entity.SHOT_COOLDOWN_FRAMES; frame++) {
            player.update();
        }
        input.held.add(GameAction.THROW_BOTTLE);
        player.update();
        input.held.remove(GameAction.THROW_BOTTLE);
        Entity bottle = game.world().projectilesHere()[0];
        for (int frame = 0; frame < 30 && bottle != null && bottle.isAlive(); frame++) {
            bottle.update();
        }
        return bottle;
    }

    private <T extends Entity> T twoTilesRight(T who) {
        who.moveTo(player.worldX() + 2 * TILE, player.worldY());
        return who;
    }

    @Test
    void aBottleMakesAMonsterDizzyWithoutHurtingIt() {
        GreenSlime slime = twoTilesRight(new GreenSlime(game));
        game.world().monstersHere()[0] = slime;
        int life = slime.life().current();
        player.pouch().add(Ammo.BOTTLE, 2);

        Entity bottle = throwRight();

        assertFalse(bottle.isAlive());
        assertTrue(slime.isDazed());
        assertFalse(slime.isStunned());
        assertEquals(life, slime.life().current());
        assertEquals(1, player.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void aDizzyMonsterStandsStillForFiveSeconds() {
        GreenSlime slime = twoTilesRight(new GreenSlime(game));
        game.world().monstersHere()[0] = slime;
        player.pouch().add(Ammo.BOTTLE, 1);
        throwRight();
        int x = slime.worldX();
        int y = slime.worldY();
        Sprite frame = slime.walkFrame();

        for (int i = 0; i < 4 * 60; i++) {
            slime.update();
        }

        assertEquals(x, slime.worldX());
        assertEquals(y, slime.worldY());
        assertEquals(frame, slime.walkFrame(), "not even its legs move");
        assertTrue(slime.isDazed());
    }

    @Test
    void aBottleMakesAPersonDizzyToo() {
        OldMan oldMan = twoTilesRight(new OldMan(game));
        game.world().npcsHere()[0] = oldMan;
        player.pouch().add(Ammo.BOTTLE, 1);

        throwRight();

        assertTrue(oldMan.isDazed());
    }

    @Test
    void withoutBottlesNothingIsThrown() {
        assertEquals(null, throwRight());
    }

    @Test
    void anEmptyBottleOnTheGroundGivesOne() {
        new EmptyBottle(game.events()).pickUp(player);

        assertEquals(1, player.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void aBoughtPackGoesStraightToThePouch() {
        TradeUseCase trade = new TradeUseCase(new StandardTradeRules());
        BottlePack pack = new BottlePack(game.events());
        int coins = player.wallet().coins();
        int slots = player.inventory().freeSlots();

        trade.buyAndUse(player.wallet(), pack, player);

        assertEquals(5, player.pouch().count(Ammo.BOTTLE));
        assertEquals(coins - pack.price(), player.wallet().coins());
        assertEquals(slots, player.inventory().freeSlots());
    }

    @Test
    void withoutCoinsThePackIsNotSold() {
        TradeUseCase trade = new TradeUseCase(new StandardTradeRules());
        player.setCoins(0);

        assertThrows(BusinessException.class, () -> trade.buyAndUse(player.wallet(), new BottlePack(game.events()), player));
        assertEquals(0, player.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void bottlesAndBulletsAreSaved() {
        player.pouch().add(Ammo.BOTTLE, 4);
        player.pouch().add(Ammo.BULLET, 30);
        PlayerSave save = new PlayerSave(game, new ItemCatalog(game.events()));
        SaveSection saved = new SaveSection();
        save.writeTo(saved);

        game.restart();
        save.readFrom(saved);

        assertEquals(4, player.pouch().count(Ammo.BOTTLE));
        assertEquals(30, player.pouch().count(Ammo.BULLET));
    }
}
