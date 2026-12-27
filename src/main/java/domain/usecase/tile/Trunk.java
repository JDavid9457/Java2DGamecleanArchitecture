package domain.usecase.tile;

import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.usecase.entity.Surroundings;

/** What is left of a dry tree after cutting it. It can be walked over. */
public class Trunk extends InteractiveTile {

    private static final String TRUNK_IMAGE = "tiles_interactive/trunk";
    private static final Box NO_COLLISION = Box.EMPTY;

    public Trunk(Surroundings game, int col, int row) {
        super(game, col, row);
        useImage(Sprite.tile(TRUNK_IMAGE));
        solidArea = NO_COLLISION;
    }
}
