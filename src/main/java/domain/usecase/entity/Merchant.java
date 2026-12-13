package domain.usecase.entity;

import java.util.List;

import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.GameContext;
import domain.usecase.item.Axe;
import domain.usecase.item.BluePotion;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.Flashlight;
import domain.usecase.item.BlueShield;
import domain.usecase.item.BottlePack;
import domain.usecase.item.Chainsaw;
import domain.usecase.item.Key;
import domain.usecase.item.MachineGun;
import domain.usecase.item.Pickaxe;
import domain.usecase.item.Pistol;
import domain.usecase.item.NormalSword;
import domain.usecase.item.RedPotion;
import domain.usecase.item.WoodShield;
import domain.usecase.text.GameText;

/** Sells and buys items. Talking to him opens the trade screen. */
public class Merchant extends Entity {

    private static final String MERCHANT_SPRITES = "npc/merchant";
    private static final Box SOLID_AREA = new Box(8, 16, 32, 32);

    public Merchant(GameContext game) {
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
        inventory().add(new RedPotion(game));
        inventory().add(new BluePotion(game));
        inventory().add(new Key(game));
        inventory().add(new NormalSword(game));
        inventory().add(new Axe(game));
        inventory().add(new Pickaxe(game));
        inventory().add(new Chainsaw(game));
        inventory().add(new BottlePack(game));
        inventory().add(new Pistol(game));
        inventory().add(new MachineGun(game));
        inventory().add(new AmmoBox(game));
        inventory().add(new Flashlight(game));
        inventory().add(new WoodShield(game));
        inventory().add(new BlueShield(game));
    }

    @Override
    public void speak() {
        super.speak();
        game.ui.merchant = this;
        events().openTrade();
    }
}
