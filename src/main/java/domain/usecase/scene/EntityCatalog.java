package domain.usecase.scene;

import static java.util.Map.entry;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import domain.contracts.Surroundings;
import domain.model.animal.PetKind;
import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.ItemId;
import domain.model.game.Ore;
import domain.model.game.Placement;
import domain.model.scene.LandmarkKind;
import domain.model.text.StoryText;
import domain.model.villager.Neighbour;
import domain.usecase.animal.Chicken;
import domain.usecase.animal.Deer;
import domain.usecase.animal.Pet;
import domain.usecase.animal.Wolf;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Merchant;
import domain.usecase.item.ItemCatalog;
import domain.usecase.machine.AiCore;
import domain.usecase.monster.Bandit;
import domain.usecase.monster.CampGuard;
import domain.usecase.monster.GreenSlime;
import domain.usecase.monster.Recruit;
import domain.usecase.monster.RobotKind;
import domain.usecase.monster.Soldier;
import domain.usecase.monster.Zombie;
import domain.usecase.object.WorldObject;
import domain.usecase.quest.Collar;
import domain.usecase.quest.CollaredPet;
import domain.usecase.quest.LabEscape;
import domain.usecase.quest.PanelErrand;
import domain.usecase.quest.RogelioErrand;
import domain.usecase.quest.VegaStart;
import domain.usecase.tile.DryTree;
import domain.usecase.tile.OreVein;
import domain.usecase.vehicle.Truck;
import domain.usecase.villager.BottlesErrand;
import domain.usecase.villager.Cook;
import domain.usecase.villager.Gunsmith;
import domain.usecase.villager.OldMan;
import domain.usecase.villager.Villager;

/**
 * Creates what the maps' content files name (a factory): "NPC OLD_MAN" gives
 * an old man. A new kind of NPC, monster or breakable tile is one line here
 * plus its class; items come from the {@link ItemCatalog}.
 */
public class EntityCatalog {

    // Breakable tiles need their tile when they are created
    private interface TileFactory {
        Entity create(Surroundings game, int col, int row);
    }

    private static final Map<String, Function<Surroundings, Entity>> NPCS = Map.ofEntries(
            entry("OLD_MAN", OldMan::new),
            entry("MERCHANT", Merchant::new),
            entry("VERA", Gunsmith::new),
            entry("COOK", Cook::new),
            entry("TRUCK", Truck::new),
            entry("AI_CORE", AiCore::new),
            entry("PLANE_WRECK", game -> new Landmark(game, LandmarkKind.PLANE_WRECK)),
            entry("SOLAR_ARRAY", game -> new Landmark(game, LandmarkKind.SOLAR_ARRAY, new PanelErrand(game))),
            entry("ARMY_TENT", game -> new Landmark(game, LandmarkKind.ARMY_TENT)),
            entry("BASE_HANGAR", game -> new Landmark(game, LandmarkKind.BASE_HANGAR)),
            entry("BASE_TOWER", game -> new Landmark(game, LandmarkKind.BASE_TOWER)),
            entry("BASE_HELICOPTER", game -> new Landmark(game, LandmarkKind.BASE_HELICOPTER)),
            entry("LAB_LOG", game -> new Landmark(game, LandmarkKind.LAB_LOG)),
            entry("LAB_DIARY", game -> new Landmark(game, LandmarkKind.LAB_DIARY)),
            entry("LAB_CONSOLE", game -> new Landmark(game, LandmarkKind.LAB_CONSOLE, new LabEscape(game)::useConsole)),
            entry("LAB_DOOR", game -> new Landmark(game, LandmarkKind.LAB_DOOR, new LabEscape(game)::tryDoor)),
            entry("PANEL_RACK", game -> new ChangingLandmark(game, LandmarkKind.PANEL_RACK,
                    new VegaStart(game)::useRack, new VegaStart(game)::isPanelConnected)),
            entry("COFFEE_MACHINE", game -> new ChangingLandmark(game, LandmarkKind.COFFEE_MACHINE,
                    new VegaStart(game)::useCoffeeMachine, new VegaStart(game)::isCoffeeMachineOff)),
            entry("ROGELIO", game -> new Villager(game, Neighbour.ROGELIO, new RogelioErrand(game))),
            entry("ELENA", game -> new Villager(game, Neighbour.ELENA)),
            entry("NICO", game -> new Villager(game, Neighbour.NICO)),
            entry("RAMON", game -> new Villager(game, Neighbour.RAMON)),
            entry("ANA", game -> new Villager(game, Neighbour.ANA)),
            entry("BRUNO", game -> new Villager(game, Neighbour.BRUNO, new BottlesErrand(game))),
            entry("SAMUEL", game -> new Villager(game, Neighbour.SAMUEL)),
            entry("LUCIA", game -> new Villager(game, Neighbour.LUCIA)),
            entry("SARA", game -> new Villager(game, Neighbour.SARA,
                    new VegaStart(game).remark(StoryText.SARA_VEGA_AWAKE))),
            entry("IRENE", game -> new Villager(game, Neighbour.IRENE,
                    new VegaStart(game).remark(StoryText.IRENE_VEGA_AWAKE))),
            entry("TOMAS", game -> new Villager(game, Neighbour.TOMAS,
                    new VegaStart(game).remark(StoryText.TOMAS_VEGA_AWAKE))),
            entry("DOG", game -> new Pet(game, PetKind.DOG)),
            entry("SIESTA", game -> new CollaredPet(game, Collar.SIESTA)),
            entry("BIT", game -> new CollaredPet(game, Collar.BIT)),
            entry("MIGA", game -> new CollaredPet(game, Collar.MIGA)),
            entry("BIGOTES", game -> new CollaredPet(game, Collar.BIGOTES)),
            entry("SARDINA", game -> new CollaredPet(game, Collar.SARDINA)),
            entry("DUNA", game -> new CollaredPet(game, Collar.DUNA)),
            entry("PEPITA", game -> new CollaredPet(game, Collar.PEPITA)),
            entry("TUERCA", game -> new CollaredPet(game, Collar.TUERCA)),
            entry("COLMILLO", game -> new CollaredPet(game, Collar.COLMILLO)),
            entry("COW", game -> new Pet(game, PetKind.COW)),
            entry("SHEEP", game -> new Pet(game, PetKind.SHEEP)));
    private static final Map<String, Function<Surroundings, Entity>> MONSTERS = Map.ofEntries(
            entry("GREEN_SLIME", GreenSlime::new),
            entry("ZOMBIE", Zombie::new),
            entry("ROBOT", RobotKind.GUARD::build),
            entry("WAR_ROBOT", RobotKind.WAR::build),
            entry("MISSILE_ROBOT", RobotKind.MISSILE::build),
            entry("ROCKET_ROBOT", RobotKind.ROCKET::build),
            entry("SAPPER_ROBOT", RobotKind.SAPPER::build),
            entry("FACTORY_ROBOT", RobotKind.FACTORY::build),
            entry("DRONE", RobotKind.DRONE::build),
            entry("MEDIC_ROBOT", RobotKind.MEDIC::build),
            entry("BANDIT", Bandit::new),
            entry("SOLDIER", Soldier::new),
            entry("RECRUIT", Recruit::new),
            entry("CAMP_GUARD", CampGuard::new),
            entry("DEER", Deer::new),
            entry("CHICKEN", Chicken::new),
            entry("WOLF", Wolf::new));
    private static final Map<String, TileFactory> TILES = Map.of(
            "DRY_TREE", DryTree::new,
            "GOLD_VEIN", (game, col, row) -> new OreVein(game, Ore.GOLD, col, row),
            "SILVER_VEIN", (game, col, row) -> new OreVein(game, Ore.SILVER, col, row),
            "RUBY_VEIN", (game, col, row) -> new OreVein(game, Ore.RUBY, col, row));

    private final Surroundings game;
    private final ItemCatalog items;

    /** @throws NullPointerException if game is null */
    public EntityCatalog(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
        this.items = new ItemCatalog(game.events());
    }

    /**
     * @param placement what to create, not null
     * @return a new entity, already in the placement's tile
     * @throws TechnicalException MAP_INVALID if no entity of that kind has that name
     */
    public WorldObject create(Placement placement) {
        WorldObject entity = switch (placement.kind()) {
            case ITEM -> items.create(itemId(placement));
            case NPC -> known(NPCS.get(placement.name()), placement).apply(game);
            case MONSTER -> known(MONSTERS.get(placement.name()), placement).apply(game);
            case TILE -> known(TILES.get(placement.name()), placement).create(game, placement.col(), placement.row());
        };
        entity.moveTo(placement.col() * game.dimensions().tileSize(), placement.row() * game.dimensions().tileSize());
        return entity;
    }

    private static ItemId itemId(Placement placement) {
        try {
            return ItemId.valueOf(placement.name());
        } catch (IllegalArgumentException e) {
            throw unknown(placement);
        }
    }

    private static <T> T known(T factory, Placement placement) {
        if (factory == null) {
            throw unknown(placement);
        }
        return factory;
    }

    private static TechnicalException unknown(Placement placement) {
        return new TechnicalException(TechnicalErrorMessage.MAP_INVALID,
                "No " + placement.kind() + " is called " + placement.name());
    }
}
