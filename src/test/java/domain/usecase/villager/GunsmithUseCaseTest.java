package domain.usecase.villager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;

/** Vera sells guns and bullets in the workshop. */
class GunsmithUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));

    @Test
    void talkingToHerOpensTheTrade() {
        GunsmithUseCase vera = new GunsmithUseCase(game);

        vera.speak();

        assertSame(vera, game.ui().merchant);
        assertTrue(vera.inventory().items().stream().anyMatch(item -> item.id() == ItemId.SHOTGUN));
        assertTrue(vera.inventory().items().stream().anyMatch(item -> item.id() == ItemId.WEAPON_KIT));
    }

    @Test
    void sheIsInTheWorkshop() {
        game.placeAllEntities();

        assertEquals(1, Arrays.stream(game.world().npcs[GameMap.HOUSE_WORKSHOP.ordinal()])
                .filter(GunsmithUseCase.class::isInstance).count());
    }
}
