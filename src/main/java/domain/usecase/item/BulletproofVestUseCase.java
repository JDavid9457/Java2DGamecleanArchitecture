package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/**
 * Worn over the clothes, it stops what is shot or thrown at the player, but
 * not bites nor blows. After some shots it is torn apart. Selecting it in the
 * inventory puts it on or takes it off.
 */
public class BulletproofVestUseCase extends ItemUseCase {

    /** Shots a new one stops. */
    public static final int SHOTS = 10;
    /** Its picture, also beside the hearts while it is worn. */
    public static final Sprite PICTURE = Sprite.tile("objects/vest");
    private static final int PRICE = 150;

    private int shotsLeft = SHOTS;

    public BulletproofVestUseCase(GameEvents events) {
        super(events);
        name = GameText.VEST;
        image = PICTURE;
        description = GameText.itemDescription(name, GameText.VEST_DESCRIPTION.with(SHOTS));
        price = PRICE;
    }

    /** @return how many more shots it stops, 0 to {@link #SHOTS} */
    public int shotsLeft() {
        return shotsLeft;
    }

    /** @param shots how many more it stops (used when loading a saved game); kept between 1 and {@link #SHOTS} */
    public void setShotsLeft(int shots) {
        shotsLeft = Math.clamp(shots, 1, SHOTS);
    }

    /**
     * It stops a shot.
     *
     * @return true if that was the last one: it is torn apart
     */
    public boolean stopShot() {
        shotsLeft = Math.max(0, shotsLeft - 1);
        return shotsLeft == 0;
    }

    @Override
    public void useFromInventory(ItemUser user) {
        user.wear(this);
    }

    @Override
    public ItemId id() {
        return ItemId.VEST;
    }
}
