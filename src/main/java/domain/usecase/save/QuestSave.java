package domain.usecase.save;

import java.util.Objects;
import java.util.stream.Stream;

import domain.model.quest.QuestLog;
import domain.model.quest.QuestStep;
import domain.model.save.Saveable;
import domain.model.save.SaveSection;

/** How far the story has gone, in saved games. Those from before there was one go on without it. */
public class QuestSave implements Saveable {

    private static final String KEY = "story";
    private static final String STEP = "step";

    private final QuestLog quests;

    /** @param quests what is saved, not null */
    public QuestSave(QuestLog quests) {
        this.quests = Objects.requireNonNull(quests, "quests");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        quests.step().ifPresent(step -> out.putString(STEP, step.name()));
    }

    @Override
    public void readFrom(SaveSection in) {
        quests.clear();
        String saved = in.getString(STEP, "");
        Stream.of(QuestStep.values()).filter(step -> step.name().equals(saved)).findFirst().ifPresent(quests::goTo);
    }
}
