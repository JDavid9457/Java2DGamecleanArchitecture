package domain.usecase.villager;

import domain.model.errand.ErrandId;
import domain.model.errand.ErrandState;
import domain.usecase.entity.Surroundings;

/**
 * The old man of the square: he wants his book of spells back. Once he has it,
 * he goes along with whoever talks to him.
 */
public class OldMan extends Villager {

    public OldMan(Surroundings game) {
        super(game, Neighbour.OLD_MAN, new LostBookErrand(game));
    }

    @Override
    public void setAction() {
        if (onPath) {
            followPlayer();
        } else {
            super.setAction();
        }
    }

    // Goes to the tile the player is standing on
    private void followPlayer() {
        int goalCol = game.player().solidBoxInWorld().x() / game.dimensions().tileSize();
        int goalRow = game.player().solidBoxInWorld().y() / game.dimensions().tileSize();
        searchPath(goalCol, goalRow);
    }

    @Override
    public void speak() {
        onPath = game.errands().state(ErrandId.LOST_BOOK) == ErrandState.DONE;
        super.speak();
    }
}
