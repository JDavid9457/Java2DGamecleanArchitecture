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
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.save.SaveSection;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.BottlePackUseCase;
import domain.usecase.item.EmptyBottleUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.rules.StandardTradeRulesUseCase;
import domain.usecase.save.PlayerSaveUseCase;
import domain.usecase.trade.TradeUseCase;
import domain.usecase.villager.OldManUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Empty bottles: picked up or bought, thrown with B, they make monsters and people dizzy. */
class BottlesTest {

    private static final int TILE = 48;

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());
    private final PlayerUseCase playerUseCase = game.player();

    // Throws a bottle to the right and lets it fly until it breaks or falls
    private EntityUseCase throwRight() {
        playerUseCase.face(Direction.RIGHT);
        for (int frame = 0; frame < EntityUseCase.SHOT_COOLDOWN_FRAMES; frame++) {
            playerUseCase.update();
        }
        input.held.add(GameAction.THROW_BOTTLE);
        playerUseCase.update();
        input.held.remove(GameAction.THROW_BOTTLE);
        EntityUseCase bottle = game.world().projectilesHere()[0];
        for (int frame = 0; frame < 30 && bottle != null && bottle.isAlive(); frame++) {
            bottle.update();
        }
        return bottle;
    }

    private <T extends EntityUseCase> T twoTilesRight(T who) {
        who.moveTo(playerUseCase.worldX() + 2 * TILE, playerUseCase.worldY());
        return who;
    }

    @Test
    void aBottleMakesAMonsterDizzyWithoutHurtingIt() {
        GreenSlimeUseCase slime = twoTilesRight(new GreenSlimeUseCase(game));
        game.world().monstersHere()[0] = slime;
        int life = slime.life().current();
        playerUseCase.pouch().add(Ammo.BOTTLE, 2);

        EntityUseCase bottle = throwRight();

        assertFalse(bottle.isAlive());
        assertTrue(slime.isDazed());
        assertFalse(slime.isStunned());
        assertEquals(life, slime.life().current());
        assertEquals(1, playerUseCase.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void aDizzyMonsterStandsStillForFiveSeconds() {
        GreenSlimeUseCase slime = twoTilesRight(new GreenSlimeUseCase(game));
        game.world().monstersHere()[0] = slime;
        playerUseCase.pouch().add(Ammo.BOTTLE, 1);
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
        OldManUseCase oldManUseCase = twoTilesRight(new OldManUseCase(game));
        game.world().npcsHere()[0] = oldManUseCase;
        playerUseCase.pouch().add(Ammo.BOTTLE, 1);

        throwRight();

        assertTrue(oldManUseCase.isDazed());
    }

    @Test
    void withoutBottlesNothingIsThrown() {
        assertEquals(null, throwRight());
    }

    @Test
    void anEmptyBottleOnTheGroundGivesOne() {
        new EmptyBottleUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(1, playerUseCase.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void aBoughtPackGoesStraightToThePouch() {
        TradeUseCase trade = new TradeUseCase(new StandardTradeRulesUseCase());
        BottlePackUseCase pack = new BottlePackUseCase(game.events());
        int coins = playerUseCase.wallet().coins();
        int slots = playerUseCase.inventory().freeSlots();

        trade.buyAndUse(playerUseCase.wallet(), pack, playerUseCase);

        assertEquals(5, playerUseCase.pouch().count(Ammo.BOTTLE));
        assertEquals(coins - pack.price(), playerUseCase.wallet().coins());
        assertEquals(slots, playerUseCase.inventory().freeSlots());
    }

    @Test
    void withoutCoinsThePackIsNotSold() {
        TradeUseCase trade = new TradeUseCase(new StandardTradeRulesUseCase());
        playerUseCase.setCoins(0);

        assertThrows(BusinessException.class, () -> trade.buyAndUse(playerUseCase.wallet(), new BottlePackUseCase(game
                .events()), playerUseCase));
        assertEquals(0, playerUseCase.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void bottlesAndBulletsAreSaved() {
        playerUseCase.pouch().add(Ammo.BOTTLE, 4);
        playerUseCase.pouch().add(Ammo.BULLET, 30);
        PlayerSaveUseCase save = new PlayerSaveUseCase(game, new ItemCatalogUseCase(game.events()));
        SaveSection saved = new SaveSection();
        save.writeTo(saved);

        game.restart();
        save.readFrom(saved);

        assertEquals(4, playerUseCase.pouch().count(Ammo.BOTTLE));
        assertEquals(30, playerUseCase.pouch().count(Ammo.BULLET));
    }
}
