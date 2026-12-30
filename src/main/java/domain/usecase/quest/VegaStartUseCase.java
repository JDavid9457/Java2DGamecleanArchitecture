package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.quest.QuestStep;
import domain.model.text.StoryText;

/**
 * The data center starts again with a single panel, a quarter of the power it needs. The player puts the panel
 * in its rack, finds out who is eating the power, unplugs it and wakes the intelligence up.
 */
public final class VegaStartUseCase {

    /** Before the rack, beside the data center. */
    static final TileLocation RACK = new TileLocation(GameMap.WORLD.ordinal(), 43, 64);
    static final TileLocation COFFEE_MACHINE = inside(13, 1);
    static final TileLocation CORE = inside(19, 6);

    private final Surroundings game;

    /** @param game the place, not null */
    public VegaStartUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    private static TileLocation inside(int col, int row) {
        return new TileLocation(GameMap.LABORATORY.ordinal(), col, row);
    }

    /** @return true once there is a panel in the rack */
    public boolean isPanelConnected() {
        return game.quests().isDone(QuestStep.CONNECT_PANEL);
    }

    /** @return true once the coffee machine is unplugged */
    public boolean isCoffeeMachineOff() {
        return game.quests().isDone(QuestStep.UNPLUG_COFFEE);
    }

    /** @return true once the intelligence is awake */
    public boolean isAwake() {
        return game.quests().isDone(QuestStep.WAKE_VEGA);
    }

    /** @return where to go now that the panel is connected: to the data center, or inside it */
    TileLocation target() {
        if (game.world().currentMap() != GameMap.LABORATORY.ordinal()) {
            return StoryGuideUseCase.LABORATORY_DOOR;
        }
        return game.quests().isAt(QuestStep.UNPLUG_COFFEE) ? COFFEE_MACHINE : CORE;
    }

    /**
     * The player looks at the rack: with a panel, they put it in.
     *
     * @return what happens; empty if there is nothing in it and nothing to put in
     */
    public Optional<String> useRack() {
        if (isPanelConnected()) {
            return Optional.of(StoryText.PANEL_RACK_ONE.text());
        }
        if (!game.quests().isAt(QuestStep.CONNECT_PANEL)
                || !SuppliesUseCase.areReady(QuestStep.TAKE_PANEL, game.player())) {
            return Optional.empty();
        }
        SuppliesUseCase.of(QuestStep.TAKE_PANEL).forEach(panel -> panel.takeFrom(game.player()));
        return Optional.of(goOn(SoundId.POWER_UP, StoryText.PANEL_CONNECTED));
    }

    /**
     * The player looks at the coffee machine: once they know what it eats, they unplug it.
     *
     * @return what happens; empty while it is only a coffee machine
     */
    public Optional<String> useCoffeeMachine() {
        if (isCoffeeMachineOff()) {
            return Optional.of(StoryText.COFFEE_MACHINE_OFF.text());
        }
        return game.quests().isAt(QuestStep.UNPLUG_COFFEE)
                ? Optional.of(goOn(SoundId.DRY_FIRE, StoryText.COFFEE_UNPLUGGED)) : Optional.empty();
    }

    /**
     * The player talks to the intelligence.
     *
     * @return what it says; empty while it has no power at all
     */
    public Optional<String> talkToVega() {
        return game.quests().step().flatMap(step -> switch (step) {
            case CHECK_VEGA -> Optional.of(goOn(SoundId.BEEP, StoryText.VEGA_NO_POWER));
            case UNPLUG_COFFEE -> Optional.of(StoryText.VEGA_STILL_NO_POWER.text());
            case WAKE_VEGA -> Optional.of(goOn(SoundId.FANFARE, StoryText.VEGA_WAKES));
            case INSTALL_TRANSLATOR -> Optional.of(goOn(SoundId.POWER_UP, StoryText.VEGA_TRANSLATOR));
            case MEET_ANIMALS -> Optional.of(StoryText.VEGA_COLLARS.text());
            case REPORT_VEGA -> Optional.of(goOn(SoundId.FANFARE, StoryText.VEGA_FAREWELL));
            case COMPLETE -> Optional.of(StoryText.VEGA_CHAT.text());
            default -> Optional.empty();
        });
    }

    private String goOn(SoundId sound, StoryText words) {
        game.quests().advance();
        game.events().playSound(sound);
        return words.text();
    }

    /**
     * @param words what someone says once the intelligence is awake, not null
     * @return what they answer: those words, or nothing special before that
     */
    public Errand remark(StoryText words) {
        Objects.requireNonNull(words, "words");
        return () -> isAwake() ? Optional.of(words.text()) : Optional.empty();
    }
}
