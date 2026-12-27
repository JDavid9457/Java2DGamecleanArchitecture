package domain.usecase.tile;

import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.usecase.entity.Surroundings;

/** What is left of a vein: loose stones that can be walked over. */
public class Rubble extends InteractiveTile {

    public Rubble(Surroundings game, int col, int row) {
        super(game, col, row);
        useImage(Sprite.tile("tiles_interactive/rubble"));
        solidArea = Box.EMPTY;
    }
}
