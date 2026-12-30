package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.errand.Errand;
import domain.model.game.SoundId;
import domain.model.quest.QuestStep;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.ItemBag;
import domain.usecase.item.SolarPanel;
import domain.usecase.monster.CampGuard;
import domain.usecase.text.StoryText;

/** The solar panels of the camp: one can be unscrewed, once nobody guards them. */
public class PanelErrand implements Errand {

    private final Surroundings game;

    /** @param game the place, not null */
    public PanelErrand(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public Optional<String> talk() {
        boolean isWanted = game.quests().isAt(QuestStep.TAKE_PANEL) || game.quests().isAt(QuestStep.CARRY_PANEL)
                || game.quests().isAt(QuestStep.REACH_VEGA) || game.quests().isAt(QuestStep.CONNECT_PANEL);
        if (!isWanted || Supplies.areReady(QuestStep.TAKE_PANEL, game.player())) {
            return Optional.empty();
        }
        return Optional.of(unscrew().text());
    }

    private StoryText unscrew() {
        SolarPanel panel = new SolarPanel(game.events());
        if (isGuarded()) {
            return StoryText.PANEL_GUARDED;
        }
        if (!ItemBag.hasRoomFor(game.player().inventory(), panel)) {
            return StoryText.PANEL_NO_ROOM;
        }
        ItemBag.store(game.player().inventory(), panel);
        game.events().playSound(SoundId.FANFARE);
        return StoryText.PANEL_TAKEN;
    }

    private boolean isGuarded() {
        return Stream.of(game.world().monstersHere())
                .anyMatch(monster -> monster instanceof CampGuard && !monster.isDying());
    }
}
