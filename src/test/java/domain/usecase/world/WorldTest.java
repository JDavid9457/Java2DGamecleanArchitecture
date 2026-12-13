package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import domain.usecase.entity.Entity;
import domain.usecase.item.Item;
import domain.usecase.item.Key;
import org.junit.jupiter.api.Test;

class WorldTest {

    private static Entity at(int worldY) {
        Entity entity = new Entity(null);
        entity.worldY = worldY;
        return entity;
    }

    @Test
    void entitiesAreDrawnFromTopToBottom() {
        World world = new World();
        Entity player = at(200);
        Entity npcBelow = at(300);
        Item itemAbove = new Key(null);
        itemAbove.worldY = 100;
        world.npcs[0][0] = npcBelow;
        world.objects[0][3] = itemAbove;

        List<Entity> order = world.entitiesToDraw(player);

        assertEquals(List.of(itemAbove, player, npcBelow), order);
    }

    @Test
    void onlyTheCurrentMapIsDrawn() {
        World world = new World();
        Entity player = at(0);
        world.npcs[1][0] = at(50);

        assertEquals(List.of(player), world.entitiesToDraw(player));

        world.goToMap(1);
        assertEquals(2, world.entitiesToDraw(player).size());
    }

    @Test
    void playerIsRequired() {
        World world = new World();
        assertThrows(NullPointerException.class, () -> world.entitiesToDraw(null));
    }

    @Test
    void theArraysOfTheCurrentMapFollowTheMapThePlayerIsOn() {
        World world = new World();

        world.goToMap(1);

        assertEquals(1, world.currentMap());
        assertSame(world.monsters[1], world.monstersHere());
        assertSame(world.objects[1], world.objectsHere());
        assertThrows(IllegalArgumentException.class, () -> world.goToMap(World.MAX_MAPS));
        assertThrows(IllegalArgumentException.class, () -> world.goToMap(-1));
    }
}
