package domain.usecase.tile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Sprite;
import domain.model.geometry.Box;

/** What is left of a dry tree after cutting it. It can be walked over. */
public class TrunkUseCase extends InteractiveTileUseCase {

    private static final String TRUNK_IMAGE = "tiles_interactive/trunk";
    private static final Box NO_COLLISION = Box.EMPTY;

    public TrunkUseCase(Surroundings game, int col, int row) {
        super(game, col, row);
        useImage(Sprite.tile(TRUNK_IMAGE));
        solidArea = NO_COLLISION;
    }
}
