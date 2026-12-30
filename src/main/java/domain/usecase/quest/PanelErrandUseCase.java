package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.model.game.SoundId;
import domain.model.quest.QuestStep;
import domain.model.text.StoryText;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.SolarPanelUseCase;
import domain.usecase.monster.CampGuardUseCase;

/** The solar panels of the camp: one can be unscrewed, once nobody guards them. */
public class PanelErrandUseCase implements Errand {

    private final Surroundings game;

    /** @param game the place, not null */
    public PanelErrandUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public Optional<String> talk() {
        boolean isWanted = game.quests().isAt(QuestStep.TAKE_PANEL) || game.quests().isAt(QuestStep.CARRY_PANEL)
                || game.quests().isAt(QuestStep.REACH_VEGA) || game.quests().isAt(QuestStep.CONNECT_PANEL);
        if (!isWanted || SuppliesUseCase.areReady(QuestStep.TAKE_PANEL, game.player())) {
            return Optional.empty();
        }
        return Optional.of(unscrew().text());
    }

    private StoryText unscrew() {
        SolarPanelUseCase panel = new SolarPanelUseCase(game.events());
        if (isGuarded()) {
            return StoryText.PANEL_GUARDED;
        }
        if (!ItemBagUseCase.hasRoomFor(game.player().inventory(), panel)) {
            return StoryText.PANEL_NO_ROOM;
        }
        ItemBagUseCase.store(game.player().inventory(), panel);
        game.events().playSound(SoundId.FANFARE);
        return StoryText.PANEL_TAKEN;
    }

    private boolean isGuarded() {
        return Stream.of(game.world().monstersHere())
                .anyMatch(monster -> monster instanceof CampGuardUseCase && !monster.isDying());
    }
}
