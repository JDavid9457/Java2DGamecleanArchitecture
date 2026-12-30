package domain.usecase.save;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.quest.QuestLog;
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;

/**
 * How far the story has gone, in saved games. Those from before there was one
 * go on without it. When all there was is done, the last step is saved too:
 * once the story grows, that game goes on from there.
 */
public class QuestSaveUseCase implements Saveable {

    private static final String KEY = "story";
    private static final String STEP = "step";
    private static final String LAST_DONE = "lastDone";
    // The last step there was before the last one done was saved
    private static final QuestStep FIRST_ENDING = QuestStep.TELL_ROGELIO;
    private static final QuestStep ENDING = QuestStep.values()[QuestStep.COMPLETE.ordinal() - 1];

    private final QuestLog quests;

    /** @param quests what is saved, not null */
    public QuestSaveUseCase(QuestLog quests) {
        this.quests = Objects.requireNonNull(quests, "quests");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        quests.step().ifPresent(step -> out.putString(STEP, step.name()));
        if (quests.isAt(QuestStep.COMPLETE)) {
            out.putString(LAST_DONE, ENDING.name());
        }
    }

    @Override
    public void readFrom(SaveSection in) {
        quests.clear();
        parse(in.getString(STEP, "")).map(step -> step == QuestStep.COMPLETE ? afterTheLastDone(in) : step)
                .ifPresent(quests::goTo);
    }

    private static QuestStep afterTheLastDone(SaveSection in) {
        return parse(in.getString(LAST_DONE, "")).orElse(FIRST_ENDING).next();
    }

    private static Optional<QuestStep> parse(String saved) {
        return Stream.of(QuestStep.values()).filter(step -> step.name().equals(saved)).findFirst();
    }
}
