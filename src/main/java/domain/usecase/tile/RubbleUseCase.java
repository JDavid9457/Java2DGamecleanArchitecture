package domain.usecase.tile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Sprite;
import domain.model.geometry.Box;

/** What is left of a vein: loose stones that can be walked over. */
public class RubbleUseCase extends InteractiveTileUseCase {

    public RubbleUseCase(Surroundings game, int col, int row) {
        super(game, col, row);
        useImage(Sprite.tile("tiles_interactive/rubble"));
        solidArea = Box.EMPTY;
    }
}
