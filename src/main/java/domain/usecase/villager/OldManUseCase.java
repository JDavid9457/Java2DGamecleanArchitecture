package domain.usecase.villager;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.ErrandId;
import domain.model.errand.ErrandState;
import domain.model.villager.Neighbour;

/**
 * The old man of the square: he wants his book of spells back. Once he has it,
 * he goes along with whoever talks to him.
 */
public class OldManUseCase extends VillagerUseCase {

    // He has his book back: he goes after the player
    private boolean following;

    public OldManUseCase(Surroundings game) {
        super(game, Neighbour.OLD_MAN, new LostBookErrandUseCase(game));
    }

    @Override
    public void setAction() {
        if (following) {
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
        following = game.errands().state(ErrandId.LOST_BOOK) == ErrandState.DONE;
        super.speak();
    }
}
