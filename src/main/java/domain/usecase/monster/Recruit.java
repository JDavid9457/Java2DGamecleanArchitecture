package domain.usecase.monster;

import domain.usecase.entity.Surroundings;
import domain.usecase.item.Pistol;
import domain.usecase.text.StoryText;

/**
 * A soldier in his first week, alone at his post: he falls soon and fires one
 * bullet at a time, with a pistol. Someone with only a sword can take his gun.
 */
public class Recruit extends Sentry {

    private static final int MAX_LIFE = 4;
    private static final int EXP_REWARD = 4;
    private static final int RELOAD_FRAMES = 80;

    /** @param game the place, not null */
    public Recruit(Surroundings game) {
        super(game, Pistol::new);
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
