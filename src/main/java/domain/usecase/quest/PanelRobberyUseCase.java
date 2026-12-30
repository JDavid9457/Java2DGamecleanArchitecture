package domain.usecase.quest;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.pathfinding.GridPoint;
import domain.model.quest.QuestStep;
import domain.model.text.StoryText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.SolarPanelUseCase;
import domain.usecase.monster.PanelThiefUseCase;
import domain.usecase.object.WorldObjectUseCase;
import domain.usecase.world.RefugeUseCase;

/**
 * On the way to the data center a thief takes the panel from the player, who
 * has to catch him. Whoever beats him before, or gets there first, keeps it.
 */
final class PanelRobberyUseCase {

    /** The town gate: near it, the thief comes out. */
    static final TileLocation GATE = new TileLocation(GameMap.WORLD.ordinal(), 47, 69);
    static final List<GridPoint> HIDEOUTS = List.of(new GridPoint(63, 71), new GridPoint(68, 60),
            new GridPoint(54, 61), new GridPoint(56, 72));
    // By the roads that lead to the gate
    static final List<GridPoint> AMBUSHES = List.of(new GridPoint(51, 62), new GridPoint(49, 79),
            new GridPoint(49, 46), new GridPoint(51, 70), new GridPoint(49, 57),
            new GridPoint(60, 54), new GridPoint(38, 53));

    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final double NEAR_TILES = 22;
    // He is not seen appearing
    private static final double OUT_OF_SIGHT_TILES = 11.5;
    // This far away he has lost the player: he tries again from somewhere else
    private static final double LOST_TILES = 18;

    private final Surroundings game;

    PanelRobberyUseCase(Surroundings game) {
        this.game = game;
    }

    /** One frame of either step: before the robbery, or after it. */
    void update() {
        if (game.quests().isAt(QuestStep.CARRY_PANEL)) {
            stalk();
        } else {
            pursue();
        }
    }

    private void stalk() {
        Optional<PanelThiefUseCase> thief = thief();
        if (thief.filter(PanelThiefUseCase::carriesLoot).isPresent()) {
            game.quests().advance();
            game.events().showMessage(StoryText.PANEL_STOLEN.text());
        } else if (thief.filter(PanelThiefUseCase::isDying).isPresent() || hasPanel() && isInLaboratory()) {
            game.quests().advance();
        } else if (hasPanel() && isOnTheWay() && thief.filter(this::isNear).isEmpty()) {
            sendTo(AMBUSHES, place -> -tilesTo(place), thief.orElseGet(this::newThief));
        }
    }

    private void pursue() {
        if (hasPanel()) {
            game.quests().advance();
            game.events().playSound(SoundId.FANFARE);
            game.events().showMessage(StoryText.PANEL_SAFE.text());
        } else if (target().isEmpty()) {
            PanelThiefUseCase thief = newThief();
            thief.carryPanel();
            sendTo(HIDEOUTS, this::tilesTo, thief);
        }
    }

    /** @return where the stolen panel is: on the ground, or on the back of the thief; empty if it is nowhere */
    Optional<TileLocation> target() {
        int tile = game.dimensions().tileSize();
        Stream<WorldObjectUseCase> lying = Stream.of(game.world().objects[WORLD])
                .filter(item -> item != null && item.id() == ItemId.SOLAR_PANEL).map(WorldObjectUseCase.class::cast);
        return Stream.concat(lying, thief().filter(PanelThiefUseCase::carriesLoot).stream()).findFirst()
                .map(there -> new TileLocation(WORLD, there.worldX() / tile, there.worldY() / tile));
    }

    /** @return true if the player has the panel with them */
    boolean hasPanel() {
        PlayerUseCase playerUseCase = game.player();
        return playerUseCase.inventory().items().stream().anyMatch(SolarPanelUseCase.class::isInstance);
    }

    private Optional<PanelThiefUseCase> thief() {
        return Stream.of(game.world().monsters[WORLD]).filter(PanelThiefUseCase.class::isInstance)
                .map(PanelThiefUseCase.class::cast).findFirst();
    }

    private PanelThiefUseCase newThief() {
        return new PanelThiefUseCase(game, HIDEOUTS);
    }

    private boolean isInLaboratory() {
        return game.world().currentMap() == GameMap.LABORATORY.ordinal();
    }

    private boolean isOnTheWay() {
        return game.world().currentMap() == WORLD && !RefugeUseCase.ANY.sheltersPlayer(game)
                && tilesTo(new GridPoint(GATE.col(), GATE.row())) <= NEAR_TILES;
    }

    private boolean isNear(PanelThiefUseCase thief) {
        return thief.senses().tilesToPlayer() <= LOST_TILES;
    }

    // The best of the places that the player cannot see; if they see them all, another time
    private void sendTo(List<GridPoint> places, ToDoubleFunction<GridPoint> worth, PanelThiefUseCase thief) {
        int tile = game.dimensions().tileSize();
        places.stream().filter(this::isOutOfSight).max(Comparator.comparingDouble(worth)).ifPresent(place -> {
            thief.moveTo(place.col() * tile, place.row() * tile);
            if (thief().isEmpty()) {
                game.world().addMonster(WORLD, thief);
            }
        });
    }

    private boolean isOutOfSight(GridPoint place) {
        return game.world().currentMap() != WORLD || tilesTo(place) >= OUT_OF_SIGHT_TILES;
    }

    private double tilesTo(GridPoint place) {
        double tile = game.dimensions().tileSize();
        return Math.hypot(game.player().worldX() / tile - place.col(), game.player().worldY() / tile - place.row());
    }
}
