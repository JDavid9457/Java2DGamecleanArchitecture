package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.exceptions.BusinessException;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/**
 * Some enemies leave it behind. It fills all the life. If the player is hurt it is used at once;
 * with full life it goes to the inventory, stacked with the others, to be
 * used later.
 */
public class MedkitUseCase extends ConsumableUseCase {

    private static final String MEDKIT_IMAGE = "objects/medkit";
    private static final int PRICE = 30;

    public MedkitUseCase(GameEvents events) {
        super(events);
        name = GameText.MEDKIT;
        image = Sprite.tile(MEDKIT_IMAGE);
        description = GameText.itemDescription(name, GameText.MEDKIT_DESCRIPTION);
        price = PRICE;
    }

    /**
     * Heals at once if the player is hurt, else it is kept.
     *
     * @throws BusinessException INVENTORY_FULL if it must be kept and there is no room; nothing changes then
     */
    @Override
    public boolean pickUp(ItemUser user) {
        if (!isUsefulFor(user)) {
            return super.pickUp(user);
        }
        heal(user);
        events().showMessage(GameText.LIFE_FILLED.text());
        return true;
    }

    // With full life it would be wasted: it stays in the inventory for later
    @Override
    protected boolean isUsefulFor(ItemUser user) {
        return user.life().current() < user.life().max();
    }

    @Override
    protected void refuse(ItemUser user) {
        events().showDialogue(GameText.LIFE_ALREADY_FULL_MEDKIT.text());
    }

    @Override
    protected void consume(ItemUser user) {
        heal(user);
        events().showDialogue(GameText.MEDKIT_USED.text());
    }

    private void heal(ItemUser user) {
        user.life().refill();
        events().playSound(SoundId.POWER_UP);
    }

    @Override
    public ItemId id() {
        return ItemId.MEDKIT;
    }
}
