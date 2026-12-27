package domain.usecase.entity;

import java.util.List;

import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.Axe;
import domain.usecase.item.Battery;
import domain.usecase.item.BluePotion;
import domain.usecase.item.BlueShield;
import domain.usecase.item.Boots;
import domain.usecase.item.BottlePack;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Chainsaw;
import domain.usecase.item.Flashlight;
import domain.usecase.item.GrenadePack;
import domain.usecase.item.Key;
import domain.usecase.item.LaserGun;
import domain.usecase.item.MachineGun;
import domain.usecase.item.MolotovPack;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Phone;
import domain.usecase.item.Pickaxe;
import domain.usecase.item.Pistol;
import domain.usecase.item.RedPotion;
import domain.usecase.text.GameText;

/** Sells and buys items. Talking to him opens the trade screen. */
public class Merchant extends Entity {

    private static final String MERCHANT_SPRITES = "npc/merchant";
    private static final Box SOLID_AREA = new Box(8, 16, 32, 32);

    public Merchant(Surroundings game) {
        super(game);
        type = EntityType.NPC;
        direction = Direction.DOWN;
        speed = 1;
        solidArea = SOLID_AREA;
        useFrontSprites(MERCHANT_SPRITES);
        dialogues = List.of(GameText.MERCHANT_GREETING);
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
        inventory().add(new Pistol(events()));
        inventory().add(new MachineGun(events()));
        inventory().add(new AmmoBox(events()));
        inventory().add(new Flashlight(events()));
        inventory().add(new BlueShield(events()));
        inventory().add(new Phone(events()));
        inventory().add(new LaserGun(events()));
        inventory().add(new Battery(events()));
        inventory().add(new BulletproofVest(events()));
        inventory().add(new Boots(events()));
        inventory().add(new GrenadePack(events()));
        inventory().add(new MolotovPack(events()));
    }

    @Override
    public void speak() {
        super.speak();
        game.openTradeWith(this);
    }
}
