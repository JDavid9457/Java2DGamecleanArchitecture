package domain.usecase.quest;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.model.game.SoundId;
import domain.model.quest.QuestStep;
import domain.model.text.StoryText;

/** The data center that was switched off tells an engineer what it needs to start again. */
public class AssessmentErrandUseCase implements Errand {

    private final Surroundings game;

    /** @param game the place, not null */
    public AssessmentErrandUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public Optional<String> talk() {
        if (!game.quests().isAt(QuestStep.ASSESS_DATA_CENTER)) {
            return Optional.empty();
        }
        game.quests().advance();
        game.events().playSound(SoundId.BEEP);
        return Optional.of(StoryText.ASSESSMENT.text());
    }
}
