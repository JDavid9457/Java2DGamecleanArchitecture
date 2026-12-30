package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.TileLocation;
import domain.model.quest.QuestStep;
import domain.model.text.StoryText;

/** Tells the player what to do now, and where. */
public class StoryGuideUseCase {

    static final TileLocation REFUGE_DOOR = inWorld(54, 28);
    static final TileLocation POND = inWorld(62, 28);
    static final TileLocation MINE_DOOR = inWorld(57, 38);
    static final TileLocation LABORATORY_DOOR = inWorld(39, 63);
    /** Where the hunter robot prowls: the meadow northwest of the refuge. */
    static final TileLocation ROBOT_MEADOW = inWorld(40, 20);

    /** The post of the recruit: between the village and the desert. */
    static final TileLocation DESERT_EDGE = inWorld(71, 44);
    /** Before the solar panels, in the camp of the soldiers. */
    static final TileLocation CAMP = inWorld(82, 41);

    private final Surroundings game;

    /** @param game the place, not null */
    public StoryGuideUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    private static TileLocation inWorld(int col, int row) {
        return new TileLocation(GameMap.WORLD.ordinal(), col, row);
    }

    /** @return what to do now, in a few words; empty if there is nothing to do */
    public Optional<String> objective() {
        return game.quests().step().filter(step -> step != QuestStep.COMPLETE).map(this::describe);
    }

    private String describe(QuestStep step) {
        if (SuppliesUseCase.areReady(step, game.player())) {
            return StoryText.BACK_TO_ROGELIO.text();
        }
        if (isForThePanel(step) && !new PanelRobberyUseCase(game).hasPanel()) {
            return StoryText.objective(QuestStep.TAKE_PANEL);
        }
        String progress = step == QuestStep.MEET_ANIMALS ? new CollarHuntUseCase(game).progress()
                : SuppliesUseCase.progress(step, game.player());
        String words = StoryText.objective(step);
        return progress.isEmpty() ? words : words + "\n" + progress;
    }

    private static boolean isForThePanel(QuestStep step) {
        return step == QuestStep.CARRY_PANEL || step == QuestStep.REACH_VEGA || step == QuestStep.CONNECT_PANEL;
    }

    /** @return where to go; empty if it is anywhere, has to be found, or there is nothing to do */
    public Optional<TileLocation> target() {
        return game.quests().step().flatMap(this::placeOf);
    }

    private Optional<TileLocation> placeOf(QuestStep step) {
        if (SuppliesUseCase.areReady(step, game.player())) {
            return Optional.of(REFUGE_DOOR);
        }
        return switch (step) {
            case WAKE_UP, BRING_WATER, TELL_ROGELIO -> Optional.of(REFUGE_DOOR);
            case FILL_CANTEEN -> Optional.of(POND);
            case SALVAGE_WIRE -> new WireTrailUseCase(game).nearest();
            case MINE_CONDUCTORS -> Optional.of(MINE_DOOR);
            case HACK_ROBOT -> Optional.of(ROBOT_MEADOW);
            case ASSESS_DATA_CENTER -> Optional.of(LABORATORY_DOOR);
            case TAKE_GUN -> new GunHuntUseCase(game).target();
            case TAKE_PANEL -> Optional.of(CAMP);
            case CARRY_PANEL, REACH_VEGA -> Optional.of(new PanelRobberyUseCase(game).hasPanel() ? LABORATORY_DOOR
                    : CAMP);
            case CONNECT_PANEL -> Optional.of(new PanelRobberyUseCase(game).hasPanel() ? VegaStartUseCase.RACK : CAMP);
            case CHECK_VEGA, UNPLUG_COFFEE, WAKE_VEGA, INSTALL_TRANSLATOR, REPORT_VEGA ->
                    Optional.of(new VegaStartUseCase(game).target());
            case MEET_ANIMALS -> new CollarHuntUseCase(game).target();
            case CATCH_THIEF -> new PanelRobberyUseCase(game).target();
            case LEAVE_LAB -> Optional.of(LabEscapeUseCase.DOOR);
            case CHOP_WOOD, UNLOCK_LAB, COMPLETE -> Optional.empty();
        };
    }
}
