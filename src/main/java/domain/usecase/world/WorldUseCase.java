package domain.usecase.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.object.WorldObjectUseCase;
import domain.usecase.tile.InteractiveTileUseCase;

/**
 * Everything that lives on the maps: items, NPCs, monsters, interactive
 * tiles, projectiles and particles, plus which map the player is on.
 * Each array is indexed as [map][slot]; an empty slot is null.
 */
public class WorldUseCase {

    public static final int MAX_MAPS = 14;
    // How many of each thing fit on one map
    public static final int MAX_OBJECTS = 200;
    public static final int MAX_NPCS = 40;
    public static final int MAX_MONSTERS = 120;
    public static final int MAX_INTERACTIVE_TILES = 50;
    public static final int MAX_PROJECTILES = 40;

    public final ItemUseCase[][] objects = new ItemUseCase[MAX_MAPS][MAX_OBJECTS];
    public final EntityUseCase[][] npcs = new EntityUseCase[MAX_MAPS][MAX_NPCS];
    public final EntityUseCase[][] monsters = new EntityUseCase[MAX_MAPS][MAX_MONSTERS];
    public final InteractiveTileUseCase[][] interactiveTiles =
            new InteractiveTileUseCase[MAX_MAPS][MAX_INTERACTIVE_TILES];
    public final EntityUseCase[][] projectiles = new EntityUseCase[MAX_MAPS][MAX_PROJECTILES];
    public final List<EntityUseCase> particles = new ArrayList<>();
    private int currentMap = 0;

    /** @return the map the player is on, 0..MAX_MAPS-1 */
    public int currentMap() {
        return currentMap;
    }

    /**
     * The player goes to another map. Fire, smoke and sparks do not come along.
     *
     * @param map 0..MAX_MAPS-1
     * @throws IllegalArgumentException if there is no such map
     */
    public void goToMap(int map) {
        if (map < 0 || map >= MAX_MAPS) {
            throw new IllegalArgumentException("map must be 0.." + (MAX_MAPS - 1) + " but was " + map);
        }
        currentMap = map;
        particles.clear();
    }

    /** @return the items of the current map; empty slots are null. The array itself, so it can be changed */
    public ItemUseCase[] objectsHere() {
        return objects[currentMap];
    }

    /** @return the NPCs of the current map; empty slots are null */
    public EntityUseCase[] npcsHere() {
        return npcs[currentMap];
    }

    /** @return the monsters of the current map; empty slots are null */
    public EntityUseCase[] monstersHere() {
        return monsters[currentMap];
    }

    /**
     * Puts something on a map, in the first free place.
     *
     * @param map         0..MAX_MAPS-1
     * @param itemUseCase already where it lies, not null
     * @return false if that map is full
     */
    public boolean addObject(int map, ItemUseCase itemUseCase) {
        return putInFreePlace(objects[map], Objects.requireNonNull(itemUseCase, "item"));
    }

    /**
     * A monster appears on a map, in its first free slot.
     *
     * @param map     0..MAX_MAPS-1
     * @param monster not null
     * @return false if the map is full: it is not there
     */
    public boolean addMonster(int map, EntityUseCase monster) {
        return putInFreePlace(monsters[map], Objects.requireNonNull(monster, "monster"));
    }

    private static <T> boolean putInFreePlace(T[] places, T newcomer) {
        for (int i = 0; i < places.length; i++) {
            if (places[i] == null) {
                places[i] = newcomer;
                return true;
            }
        }
        return false;
    }

    /** @return what cannot be walked through on the current map, besides its tiles and the monsters */
    public Stream<WorldObjectUseCase> solidThingsHere() {
        Stream<WorldObjectUseCase> things = Stream.of(objectsHere()).filter(itemUseCase -> itemUseCase != null
                && itemUseCase.isSolid())
                .map(WorldObjectUseCase.class::cast);
        Stream<WorldObjectUseCase> trees = Stream.of(interactiveTilesHere())
                .filter(tile -> tile != null && tile.isDestructible()).map(WorldObjectUseCase.class::cast);
        return Stream.concat(things, Stream.concat(trees, Stream.of(npcsHere()).filter(Objects::nonNull)));
    }

    /** @return the interactive tiles of the current map; empty slots are null */
    public InteractiveTileUseCase[] interactiveTilesHere() {
        return interactiveTiles[currentMap];
    }

    /** @return the projectiles of the current map; empty slots are null */
    public EntityUseCase[] projectilesHere() {
        return projectiles[currentMap];
    }

    /** Updates every entity of the current map for one frame. */
    public void update() {
        updateEach(npcs[currentMap]);
        updateMonsters();
        updateProjectiles();
        updateParticles();
        updateEach(interactiveTiles[currentMap]);
    }

    private static void updateEach(EntityUseCase[] entities) {
        for (EntityUseCase entity : entities) {
            if (entity != null) {
                entity.update();
            }
        }
    }

    // Dead monsters drop their item and disappear
    private void updateMonsters() {
        EntityUseCase[] slots = monsters[currentMap];
        for (int i = 0; i < slots.length; i++) {
            EntityUseCase monster = slots[i];
            if (monster == null) {
                continue;
            }
            if (monster.isAlive() && !monster.isDying()) {
                monster.update();
            }
            if (monster.isDying()) {
                monster.updateDying();
            }
            if (!monster.isAlive()) {
                monster.dropLoot();
                slots[i] = null;
            }
        }
    }

    private void updateProjectiles() {
        EntityUseCase[] shots = projectiles[currentMap];
        for (int i = 0; i < shots.length; i++) {
            if (shots[i] != null && shots[i].isAlive()) {
                shots[i].update();
            }
            if (shots[i] != null && !shots[i].isAlive()) {
                shots[i] = null;
            }
        }
    }

    // A copy: while they move, some throw others (flames that tear a zombie's arm off)
    private void updateParticles() {
        for (EntityUseCase particle : List.copyOf(particles)) {
            if (particle.isAlive()) {
                particle.update();
            }
        }
        particles.removeIf(particle -> !particle.isAlive());
    }

    /**
     * Entities to draw on the current map, sorted from top to bottom so
     * that the ones further down the screen are drawn in front.
     *
     * @param player the player, not null (drawn together with the others)
     * @return a new list; interactive tiles are not included (they are drawn first)
     */
    public List<WorldObjectUseCase> entitiesToDraw(EntityUseCase player) {
        List<WorldObjectUseCase> entities = new ArrayList<>();
        entities.add(Objects.requireNonNull(player, "player"));
        addPresent(entities, npcs[currentMap]);
        addPresent(entities, objects[currentMap]);
        addPresent(entities, monsters[currentMap]);
        addPresent(entities, projectiles[currentMap]);
        entities.addAll(particles);
        entities.sort(Comparator.comparingInt(WorldObjectUseCase::depth));
        return entities;
    }

    /**
     * Who can say something: the player, the NPCs and the monsters of the
     * current map, sorted from top to bottom.
     *
     * @param player the player, not null
     * @return a new list
     */
    public List<EntityUseCase> speakers(EntityUseCase player) {
        List<EntityUseCase> speakers = new ArrayList<>();
        speakers.add(Objects.requireNonNull(player, "player"));
        addPresent(speakers, npcs[currentMap]);
        addPresent(speakers, monsters[currentMap]);
        speakers.sort(Comparator.comparingInt(speaker -> speaker.worldY()));
        return speakers;
    }

    private static <T> void addPresent(List<? super T> target, T[] entities) {
        for (T entity : entities) {
            if (entity != null) {
                target.add(entity);
            }
        }
    }
}
