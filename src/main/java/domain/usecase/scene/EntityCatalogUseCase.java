package domain.usecase.scene;

import static java.util.Map.entry;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import domain.model.animal.PetKind;
import domain.model.craft.Bench;
import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.ItemId;
import domain.model.game.Ore;
import domain.model.game.Placement;
import domain.model.scene.LandmarkKind;
import domain.model.text.StoryText;
import domain.model.villager.Neighbour;
import domain.usecase.animal.ChickenUseCase;
import domain.usecase.animal.DeerUseCase;
import domain.usecase.animal.PetUseCase;
import domain.usecase.animal.WolfUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.MerchantUseCase;
import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.machine.AiCoreUseCase;
import domain.usecase.monster.BanditUseCase;
import domain.usecase.monster.CampGuardUseCase;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.monster.RecruitUseCase;
import domain.usecase.monster.RobotKindUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.monster.SoldierUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.object.WorldObjectUseCase;
import domain.usecase.quest.CollarUseCase;
import domain.usecase.quest.CollaredPetUseCase;
import domain.usecase.quest.LabEscapeUseCase;
import domain.usecase.quest.PanelErrandUseCase;
import domain.usecase.quest.RogelioErrandUseCase;
import domain.usecase.quest.VegaStartUseCase;
import domain.usecase.tile.DryTreeUseCase;
import domain.usecase.tile.OreVeinUseCase;
import domain.usecase.vehicle.TruckUseCase;
import domain.usecase.villager.CookUseCase;
import domain.usecase.villager.CrafterUseCase;
import domain.usecase.villager.GunsmithUseCase;
import domain.usecase.villager.OldManUseCase;
import domain.usecase.villager.VillagerUseCase;

/**
 * Creates what the maps' content files name (a factory): "NPC OLD_MAN" gives
 * an old man. A new kind of NPC, monster or breakable tile is one line here
 * plus its class; items come from the {@link ItemCatalogUseCase}.
 */
public class EntityCatalogUseCase {

    // Breakable tiles need their tile when they are created
    private interface TileFactory {
        EntityUseCase create(Surroundings game, int col, int row);
    }

    private static final Map<String, Function<Surroundings, EntityUseCase>> NPCS = Map.ofEntries(
            entry("OLD_MAN", OldManUseCase::new),
            entry("MERCHANT", MerchantUseCase::new),
            entry("VERA", GunsmithUseCase::new),
            entry("COOK", CookUseCase::new),
            entry("TRUCK", TruckUseCase::new),
            entry("AI_CORE", AiCoreUseCase::new),
            entry("PLANE_WRECK", game -> new LandmarkUseCase(game, LandmarkKind.PLANE_WRECK)),
            entry("SOLAR_ARRAY", game -> new LandmarkUseCase(game, LandmarkKind.SOLAR_ARRAY,
            new PanelErrandUseCase(game))),
            entry("ARMY_TENT", game -> new LandmarkUseCase(game, LandmarkKind.ARMY_TENT)),
            entry("BASE_HANGAR", game -> new LandmarkUseCase(game, LandmarkKind.BASE_HANGAR)),
            entry("BASE_TOWER", game -> new LandmarkUseCase(game, LandmarkKind.BASE_TOWER)),
            entry("BASE_HELICOPTER", game -> new LandmarkUseCase(game, LandmarkKind.BASE_HELICOPTER)),
            entry("LAB_LOG", game -> new LandmarkUseCase(game, LandmarkKind.LAB_LOG)),
            entry("LAB_DIARY", game -> new LandmarkUseCase(game, LandmarkKind.LAB_DIARY)),
            entry("LAB_CONSOLE", game -> new LandmarkUseCase(game, LandmarkKind.LAB_CONSOLE,
            new LabEscapeUseCase(game)::useConsole)),
            entry("LAB_DOOR", game -> new LandmarkUseCase(game, LandmarkKind.LAB_DOOR,
            new LabEscapeUseCase(game)::tryDoor)),
            entry("PANEL_RACK", game -> new ChangingLandmarkUseCase(game, LandmarkKind.PANEL_RACK,
                    new VegaStartUseCase(game)::useRack, new VegaStartUseCase(game)::isPanelConnected)),
            entry("COFFEE_MACHINE", game -> new ChangingLandmarkUseCase(game, LandmarkKind.COFFEE_MACHINE,
                    new VegaStartUseCase(game)::useCoffeeMachine, new VegaStartUseCase(game)::isCoffeeMachineOff)),
            entry("ROGELIO", game -> new VillagerUseCase(game, Neighbour.ROGELIO, new RogelioErrandUseCase(game))),
            entry("ELENA", game -> new VillagerUseCase(game, Neighbour.ELENA)),
            entry("NICO", game -> new VillagerUseCase(game, Neighbour.NICO)),
            entry("RAMON", game -> new VillagerUseCase(game, Neighbour.RAMON)),
            entry("ANA", game -> new VillagerUseCase(game, Neighbour.ANA)),
            entry("BRUNO", game -> new CrafterUseCase(game, Neighbour.BRUNO, Bench.GADGETS)),
            entry("EFRAIN", game -> new CrafterUseCase(game, Neighbour.EFRAIN, Bench.ROBOTS)),
            entry("SAMUEL", game -> new VillagerUseCase(game, Neighbour.SAMUEL)),
            entry("LUCIA", game -> new VillagerUseCase(game, Neighbour.LUCIA)),
            entry("SARA", game -> new VillagerUseCase(game, Neighbour.SARA,
                    new VegaStartUseCase(game).remark(StoryText.SARA_VEGA_AWAKE))),
            entry("IRENE", game -> new VillagerUseCase(game, Neighbour.IRENE,
                    new VegaStartUseCase(game).remark(StoryText.IRENE_VEGA_AWAKE))),
            entry("TOMAS", game -> new VillagerUseCase(game, Neighbour.TOMAS,
                    new VegaStartUseCase(game).remark(StoryText.TOMAS_VEGA_AWAKE))),
            entry("DOG", game -> new PetUseCase(game, PetKind.DOG)),
            entry("SIESTA", game -> new CollaredPetUseCase(game, CollarUseCase.SIESTA)),
            entry("BIT", game -> new CollaredPetUseCase(game, CollarUseCase.BIT)),
            entry("MIGA", game -> new CollaredPetUseCase(game, CollarUseCase.MIGA)),
            entry("BIGOTES", game -> new CollaredPetUseCase(game, CollarUseCase.BIGOTES)),
            entry("SARDINA", game -> new CollaredPetUseCase(game, CollarUseCase.SARDINA)),
            entry("DUNA", game -> new CollaredPetUseCase(game, CollarUseCase.DUNA)),
            entry("PEPITA", game -> new CollaredPetUseCase(game, CollarUseCase.PEPITA)),
            entry("TUERCA", game -> new CollaredPetUseCase(game, CollarUseCase.TUERCA)),
            entry("COLMILLO", game -> new CollaredPetUseCase(game, CollarUseCase.COLMILLO)),
            entry("COW", game -> new PetUseCase(game, PetKind.COW)),
            entry("SHEEP", game -> new PetUseCase(game, PetKind.SHEEP)));
    private static final Map<String, Function<Surroundings, EntityUseCase>> MONSTERS = Map.ofEntries(
            entry("GREEN_SLIME", GreenSlimeUseCase::new),
            entry("ZOMBIE", ZombieUseCase::new),
            entry("ROBOT", RobotKindUseCase.GUARD::build),
            entry("WAR_ROBOT", RobotKindUseCase.WAR::build),
            entry("MISSILE_ROBOT", RobotKindUseCase.MISSILE::build),
            entry("ROCKET_ROBOT", RobotKindUseCase.ROCKET::build),
            entry("SAPPER_ROBOT", RobotKindUseCase.SAPPER::build),
            entry("FACTORY_ROBOT", RobotKindUseCase.FACTORY::build),
            entry("DRONE", RobotKindUseCase.DRONE::build),
            entry("MEDIC_ROBOT", RobotKindUseCase.MEDIC::build),
            entry("PATROL_ROBOT", game -> onTheRoad(RobotKindUseCase.GUARD, game)),
            entry("PATROL_WAR_ROBOT", game -> onTheRoad(RobotKindUseCase.WAR, game)),
            entry("PATROL_ROCKET_ROBOT", game -> onTheRoad(RobotKindUseCase.ROCKET, game)),
            entry("PATROL_FACTORY_ROBOT", game -> onTheRoad(RobotKindUseCase.FACTORY, game)),
            entry("PATROL_DRONE", game -> onTheRoad(RobotKindUseCase.DRONE, game)),
            entry("BANDIT", BanditUseCase::new),
            entry("SOLDIER", SoldierUseCase::new),
            entry("RECRUIT", RecruitUseCase::new),
            entry("CAMP_GUARD", CampGuardUseCase::new),
            entry("DEER", DeerUseCase::new),
            entry("CHICKEN", ChickenUseCase::new),
            entry("WOLF", WolfUseCase::new));
    private static final Map<String, TileFactory> TILES = Map.of(
            "DRY_TREE", DryTreeUseCase::new,
            "GOLD_VEIN", (game, col, row) -> new OreVeinUseCase(game, Ore.GOLD, col, row),
            "SILVER_VEIN", (game, col, row) -> new OreVeinUseCase(game, Ore.SILVER, col, row),
            "RUBY_VEIN", (game, col, row) -> new OreVeinUseCase(game, Ore.RUBY, col, row));

    private final Surroundings game;
    private final ItemCatalogUseCase items;

    /** @throws NullPointerException if game is null */
    public EntityCatalogUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
        this.items = new ItemCatalogUseCase(game.events());
    }

    /**
     * @param placement what to create, not null
     * @return a new entity, already in the placement's tile
     * @throws TechnicalException MAP_INVALID if no entity of that kind has that name
     */
    public WorldObjectUseCase create(Placement placement) {
        WorldObjectUseCase entity = switch (placement.kind()) {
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

    private static RobotUseCase onTheRoad(RobotKindUseCase kind, Surroundings game) {
        RobotUseCase robot = kind.build(game);
        robot.patrolTheRoads();
        return robot;
    }
}
