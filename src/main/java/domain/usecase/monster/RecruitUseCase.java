package domain.usecase.monster;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.text.StoryText;
import domain.usecase.item.PistolUseCase;

/**
 * A soldier in his first week, alone at his post: he falls soon and fires one
 * bullet at a time, with a pistol. Someone with only a sword can take his gun.
 */
public class RecruitUseCase extends SentryUseCase {

    private static final int MAX_LIFE = 4;
    private static final int EXP_REWARD = 4;
    private static final int RELOAD_FRAMES = 80;

    /** @param game the place, not null */
    public RecruitUseCase(Surroundings game) {
        super(game, PistolUseCase::new);
        name = StoryText.RECRUIT;
        life().resetTo(MAX_LIFE);
        defense = 0;
        exp = EXP_REWARD;
    }

    @Override
    protected int burst() {
        return 1;
    }

    @Override
    protected int restFrames() {
        return RELOAD_FRAMES;
    }
}
