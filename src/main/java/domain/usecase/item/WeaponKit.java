package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** Parts and tools: they improve the weapon in hand for good, up to three times each. */
public class WeaponKit extends Consumable {

    private static final String IMAGE = "objects/weapon_kit";
    private static final int PRICE = 240;

    public WeaponKit(GameEvents events) {
        super(events);
        name = GameText.WEAPON_KIT;
        image = Sprite.tile(IMAGE);
        description = GameText.itemDescription(name, GameText.WEAPON_KIT_DESCRIPTION);
        price = PRICE;
    }

    @Override
    protected boolean isUsefulFor(ItemUser user) {
        return user.weapon().canImprove();
    }

    @Override
    protected void refuse(ItemUser user) {
        events().showDialogue(GameText.WEAPON_AT_ITS_BEST.formatted(user.weapon().name()));
    }

    @Override
    protected void consume(ItemUser user) {
        Weapon weapon = user.weapon();
        weapon.setUpgrades(weapon.upgrades() + 1);
        // In hand again: its new strength counts from now on
        user.equip(weapon);
        events().playSound(SoundId.POWER_UP);
        events().showDialogue(GameText.WEAPON_IMPROVED.formatted(weapon.name(), weapon.mark()));
    }

    @Override
    public ItemId id() {
        return ItemId.WEAPON_KIT;
    }
}
