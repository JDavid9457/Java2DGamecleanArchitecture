package domain.usecase.item;

import domain.model.exceptions.BusinessException;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/**
 * Some enemies leave it behind. If the player is hurt it heals them at once;
 * with full life it goes to the inventory, stacked with the others, to be
 * used later.
 */
public class Medkit extends Consumable {

    private static final String MEDKIT_IMAGE = "objects/medkit";
    private static final int LIFE = 4;
    private static final int PRICE = 30;

    public Medkit(Surroundings game) {
        super(game);
        name = GameText.MEDKIT;
        down1 = Sprite.tile(MEDKIT_IMAGE);
        description = GameText.itemDescription(name, GameText.MEDKIT_DESCRIPTION.formatted(LIFE));
        price = PRICE;
    }

    /**
     * Heals at once if the player is hurt, else it is kept.
     *
     * @throws BusinessException INVENTORY_FULL if it must be kept and there is no room; nothing changes then
     */
    @Override
    public boolean pickUp(Player player) {
        if (!isUsefulFor(player)) {
            return super.pickUp(player);
        }
        heal(player);
        events().showMessage(GameText.LIFE_GAINED.formatted(LIFE));
        return true;
    }

    // With full life it would be wasted: it stays in the inventory for later
    @Override
    protected boolean isUsefulFor(Player player) {
        return player.life().current() < player.life().max();
    }

    @Override
    protected void refuse(Player player) {
        events().showDialogue(GameText.LIFE_ALREADY_FULL_MEDKIT);
    }

    @Override
    protected void consume(Player player) {
        heal(player);
        events().showDialogue(GameText.MEDKIT_USED.formatted(LIFE));
    }

    private void heal(Player player) {
        player.life().restore(LIFE);
        events().playSound(SoundId.POWER_UP);
    }

    @Override
    public ItemId id() {
        return ItemId.MEDKIT;
    }
}
