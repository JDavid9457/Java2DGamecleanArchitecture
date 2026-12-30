package domain.usecase.tile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.PlayerUseCase;

/** A dry tree that blocks the way until it is cut down with the axe. */
public class DryTreeUseCase extends InteractiveTileUseCase {

    private static final String DRYTREE_IMAGE = "tiles_interactive/drytree";
    private static final int HITS_TO_CUT = 3;
    private static final int WOOD_CHIPS = 0x41321E; // brown

    public DryTreeUseCase(Surroundings game, int col, int row) {
        super(game, col, row);
        useImage(Sprite.tile(DRYTREE_IMAGE));
        destructible = true;
        life().resetTo(HITS_TO_CUT);
    }

    @Override
    public boolean isCorrectItem(PlayerUseCase playerUseCase) {
        return playerUseCase.equipment().weapon().cutsTrees();
    }

    @Override
    public void playSe() {
        events().playSound(SoundId.CUT_TREE);
    }

    @Override
    public InteractiveTileUseCase getDestroyedForm() {
        return new TrunkUseCase(game, worldX / game.dimensions().tileSize(), worldY / game.dimensions().tileSize());
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(WOOD_CHIPS);
    }
}
