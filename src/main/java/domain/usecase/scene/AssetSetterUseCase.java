package domain.usecase.scene;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameMap;
import domain.model.game.Placement;
import domain.model.map.gateway.MapLoader;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.tile.InteractiveTileUseCase;
import domain.usecase.world.WorldUseCase;

/**
 * Puts the items, characters, monsters and breakable tiles of every map in
 * their starting places, as the maps' content files say (read through the
 * MapLoader port). Placing again first empties what was there.
 */
public class AssetSetterUseCase {

    private final WorldUseCase worldUseCase;
    private final EntityCatalogUseCase catalog;
    // Read once: what each map has at the start
    private final Map<GameMap, List<Placement>> content = new EnumMap<>(GameMap.class);

    /**
     * @throws domain.model.exceptions.TechnicalException MAP_INVALID if a content file is badly written
     */
    public AssetSetterUseCase(Surroundings game, MapLoader mapLoader) {
        this.worldUseCase = game.world();
        this.catalog = new EntityCatalogUseCase(game);
        for (GameMap map : GameMap.values()) {
            content.put(map, mapLoader.placements(map));
        }
    }

    /** Items lying on the maps (taken ones and dropped loot disappear). */
    public void placeObjects() {
        place(Placement.Kind.ITEM, worldUseCase.objects, ItemUseCase.class);
    }

    public void placeNpcs() {
        place(Placement.Kind.NPC, worldUseCase.npcs, EntityUseCase.class);
    }

    /** Monsters come back, all of them alive. */
    public void placeMonsters() {
        place(Placement.Kind.MONSTER, worldUseCase.monsters, EntityUseCase.class);
    }

    /** Monsters come back, all of them alive, but those on the player's side stay as they are. */
    public void bringMonstersBack() {
        Map<GameMap, List<EntityUseCase>> allies = new EnumMap<>(GameMap.class);
        for (GameMap map : GameMap.values()) {
            allies.put(map, Arrays.stream(worldUseCase.monsters[map.ordinal()])
                    .filter(monster -> monster != null && monster.isOnPlayersSide()).toList());
        }
        placeMonsters();
        allies.forEach((map, here) -> here.forEach(ally -> worldUseCase.addMonster(map.ordinal(), ally)));
    }

    /** Cut trees grow again. */
    public void placeInteractiveTiles() {
        place(Placement.Kind.TILE, worldUseCase.interactiveTiles, InteractiveTileUseCase.class);
    }

    // Each map's array is emptied, then filled in the order of its content file
    private <T> void place(Placement.Kind kind, T[][] slots, Class<T> type) {
        for (GameMap map : GameMap.values()) {
            T[] here = slots[map.ordinal()];
            Arrays.fill(here, null);
            int slot = 0;
            for (Placement placement : content.get(map)) {
                if (placement.kind() == kind) {
                    here[slot(slot++, here.length, map)] = type.cast(catalog.create(placement));
                }
            }
        }
    }

    private static int slot(int slot, int capacity, GameMap map) {
        if (slot >= capacity) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_INVALID,
                    map.fileName() + " has more than " + capacity + " of one kind");
        }
        return slot;
    }
}
