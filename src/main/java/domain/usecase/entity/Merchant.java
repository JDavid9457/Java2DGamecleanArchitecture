package domain.usecase.entity;

import domain.contracts.Surroundings;
import domain.model.text.GameText;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.Axe;
import domain.usecase.item.Battery;
import domain.usecase.item.BluePotion;
import domain.usecase.item.BlueShield;
import domain.usecase.item.Boots;
import domain.usecase.item.BottlePack;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Chainsaw;
import domain.usecase.item.Cigarette;
import domain.usecase.item.Flashlight;
import domain.usecase.item.GrenadePack;
import domain.usecase.item.Key;
import domain.usecase.item.Liquor;
import domain.usecase.item.MolotovPack;
import domain.usecase.item.Mushroom;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Phone;
import domain.usecase.item.Pickaxe;
import domain.usecase.item.RedPotion;

/** Sells and buys items. Talking to him opens the trade screen. */
public class Merchant extends Trader {

    private static final String MERCHANT_SPRITES = "npc/merchant";

    public Merchant(Surroundings game) {
        super(game, MERCHANT_SPRITES, GameText.MERCHANT_GREETING);
        setItems();
    }

    public void setItems() {
        inventory().add(new RedPotion(events()));
        inventory().add(new BluePotion(events()));
        inventory().add(new Key(events()));
        inventory().add(new NormalSword(events()));
        inventory().add(new Axe(events()));
        inventory().add(new Pickaxe(events()));
        inventory().add(new Chainsaw(events()));
        inventory().add(new BottlePack(events()));
        inventory().add(new Liquor(events()));
        inventory().add(new Cigarette(events()));
        inventory().add(new AmmoBox(events()));
        inventory().add(new Flashlight(events()));
        inventory().add(new BlueShield(events()));
        inventory().add(new Phone(events()));
        inventory().add(new Mushroom(events()));
        inventory().add(new Battery(events()));
        inventory().add(new BulletproofVest(events()));
        inventory().add(new Boots(events()));
        inventory().add(new GrenadePack(events()));
        inventory().add(new MolotovPack(events()));
    }
}
