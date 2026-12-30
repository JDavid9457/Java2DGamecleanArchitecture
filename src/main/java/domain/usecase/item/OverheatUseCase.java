package domain.usecase.item;

import domain.model.validation.Preconditions;

/**
 * A tool that gets hot: after cutting so many trees it does not work until it
 * has cooled down for a while. It cools down whether it is in hand or not.
 */
public final class OverheatUseCase {

    private final int treesToOverheat;
    private final int coolingFrames;
    private int trees;
    private int coolingLeft;

    /**
     * @param treesToOverheat trees cut before it gets too hot, &gt;= 1
     * @param coolingFrames   frames it then needs to cool down (60 a second), &gt;= 1
     * @throws IllegalArgumentException if a number is less than 1
     */
    public OverheatUseCase(int treesToOverheat, int coolingFrames) {
        this.treesToOverheat = Preconditions.requirePositive(treesToOverheat, "treesToOverheat");
        this.coolingFrames = Preconditions.requirePositive(coolingFrames, "coolingFrames");
    }

    /**
     * One more tree cut.
     *
     * @return true if this tree made it too hot
     */
    public boolean treeCut() {
        if (isHot()) {
            return false;
        }
        trees++;
        if (trees < treesToOverheat) {
            return false;
        }
        trees = 0;
        coolingLeft = coolingFrames;
        return true;
    }

    /** One frame passes: a hot tool cools down a bit. */
    public void tick() {
        if (coolingLeft > 0) {
            coolingLeft--;
        }
    }

    /** True while it is too hot to work. */
    public boolean isHot() {
        return coolingLeft > 0;
    }

    /** @return trees cut since it last cooled down, 0..treesToOverheat-1 */
    public int treesCut() {
        return trees;
    }

    /** @return how hot it still is: 1 just overheated, 0 cool */
    public double heatLeft() {
        return (double) coolingLeft / coolingFrames;
    }
}
