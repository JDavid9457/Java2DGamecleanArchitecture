package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.monster.GreenSlimeUseCase;
import org.junit.jupiter.api.Test;

/** A knocked out or dizzy monster stays where it is and does not hurt the player. */
class KnockOutTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final GreenSlimeUseCase slime = new GreenSlimeUseCase(game);

    private GreenSlimeUseCase nextToThePlayer() {
        slime.moveTo(game.player().worldX() + TILE, game.player().worldY());
        game.world().monstersHere()[0] = slime;
        return slime;
    }

    @Test
    void aKnockedOutMonsterDoesNotMoveUntilItWakesUp() {
        nextToThePlayer().stun(60);
        int x = slime.worldX();
        int y = slime.worldY();

        for (int frame = 0; frame < 60; frame++) {
            slime.update();
        }
        assertEquals(x, slime.worldX());
        assertEquals(y, slime.worldY());
        assertFalse(slime.isDazed());
    }

    @Test
    void aDizzyMonsterStaysStillLikeAStunnedOne() {
        nextToThePlayer().makeDizzy(120);
        slime.moveBy(3 * TILE, 0);
        int x = slime.worldX();
        int y = slime.worldY();

        for (int frame = 0; frame < 60; frame++) {
            slime.update();
        }

        assertTrue(slime.isDazed());
        assertEquals(x, slime.worldX());
        assertEquals(y, slime.worldY());
    }

    @Test
    void aDazedMonsterDoesNotHurtThePlayer() {
        nextToThePlayer().makeDizzy(120);
        int life = game.player().life().current();

        game.player().combat().contactMonster(0);

        assertEquals(life, game.player().life().current());
    }
}
