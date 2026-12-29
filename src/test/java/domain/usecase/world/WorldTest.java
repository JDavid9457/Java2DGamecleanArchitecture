package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import domain.model.gateways.GameEvents;
import domain.usecase.FakePorts;
import domain.usecase.entity.Entity;
import domain.usecase.item.Item;
import domain.usecase.item.Key;
import domain.usecase.object.WorldObject;

class WorldTest {

    private static final GameEvents EVENTS = new FakePorts.Events();

    private static Entity at(int worldY) {
        Entity entity = new Entity(null);
        entity.moveTo(entity.worldX(), worldY);
        return entity;
    }

    @Test
    void entitiesAreDrawnFromTopToBottom() {
        World world = new World();
        Entity player = at(200);
        Entity npcBelow = at(300);
        Item itemAbove = new Key(EVENTS);
        itemAbove.moveTo(itemAbove.worldX(), 100);
        world.npcs[0][0] = npcBelow;
        world.objects[0][3] = itemAbove;

        List<WorldObject> order = world.entitiesToDraw(player);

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
    void onlyThePlayerTheNpcsAndTheMonstersSpeak() {
        World world = new World();
        Entity player = at(200);
        Entity npc = at(300);
        Entity monster = at(100);
        world.npcs[0][0] = npc;
        world.monsters[0][0] = monster;
        world.objects[0][0] = new Key(EVENTS);
        world.projectiles[0][0] = at(50);

        assertEquals(List.of(monster, player, npc), world.speakers(player));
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
