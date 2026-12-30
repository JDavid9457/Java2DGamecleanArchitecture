package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import domain.model.game.gateway.GameEvents;
import domain.usecase.FakePorts;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.KeyUseCase;
import domain.usecase.object.WorldObjectUseCase;

class WorldUseCaseTest {

    private static final GameEvents EVENTS = new FakePorts.Events();

    private static EntityUseCase at(int worldY) {
        EntityUseCase entityUseCase = new EntityUseCase(null);
        entityUseCase.moveTo(entityUseCase.worldX(), worldY);
        return entityUseCase;
    }

    @Test
    void entitiesAreDrawnFromTopToBottom() {
        WorldUseCase worldUseCase = new WorldUseCase();
        EntityUseCase player = at(200);
        EntityUseCase npcBelow = at(300);
        ItemUseCase itemAbove = new KeyUseCase(EVENTS);
        itemAbove.moveTo(itemAbove.worldX(), 100);
        worldUseCase.npcs[0][0] = npcBelow;
        worldUseCase.objects[0][3] = itemAbove;

        List<WorldObjectUseCase> order = worldUseCase.entitiesToDraw(player);

        assertEquals(List.of(itemAbove, player, npcBelow), order);
    }

    @Test
    void onlyTheCurrentMapIsDrawn() {
        WorldUseCase worldUseCase = new WorldUseCase();
        EntityUseCase player = at(0);
        worldUseCase.npcs[1][0] = at(50);

        assertEquals(List.of(player), worldUseCase.entitiesToDraw(player));

        worldUseCase.goToMap(1);
        assertEquals(2, worldUseCase.entitiesToDraw(player).size());
    }

    @Test
    void onlyThePlayerTheNpcsAndTheMonstersSpeak() {
        WorldUseCase worldUseCase = new WorldUseCase();
        EntityUseCase player = at(200);
        EntityUseCase npc = at(300);
        EntityUseCase monster = at(100);
        worldUseCase.npcs[0][0] = npc;
        worldUseCase.monsters[0][0] = monster;
        worldUseCase.objects[0][0] = new KeyUseCase(EVENTS);
        worldUseCase.projectiles[0][0] = at(50);

        assertEquals(List.of(monster, player, npc), worldUseCase.speakers(player));
    }

    @Test
    void playerIsRequired() {
        WorldUseCase worldUseCase = new WorldUseCase();
        assertThrows(NullPointerException.class, () -> worldUseCase.entitiesToDraw(null));
    }

    @Test
    void theArraysOfTheCurrentMapFollowTheMapThePlayerIsOn() {
        WorldUseCase worldUseCase = new WorldUseCase();

        worldUseCase.goToMap(1);

        assertEquals(1, worldUseCase.currentMap());
        assertSame(worldUseCase.monsters[1], worldUseCase.monstersHere());
        assertSame(worldUseCase.objects[1], worldUseCase.objectsHere());
        assertThrows(IllegalArgumentException.class, () -> worldUseCase.goToMap(WorldUseCase.MAX_MAPS));
        assertThrows(IllegalArgumentException.class, () -> worldUseCase.goToMap(-1));
    }
}
