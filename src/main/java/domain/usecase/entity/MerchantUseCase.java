package domain.usecase.entity;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.text.GameText;
import domain.usecase.item.AmmoBoxUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.BatteryUseCase;
import domain.usecase.item.BluePotionUseCase;
import domain.usecase.item.BlueShieldUseCase;
import domain.usecase.item.BootsUseCase;
import domain.usecase.item.BottlePackUseCase;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.item.ChainsawUseCase;
import domain.usecase.item.CigaretteUseCase;
import domain.usecase.item.FlashlightUseCase;
import domain.usecase.item.GrenadePackUseCase;
import domain.usecase.item.KeyUseCase;
import domain.usecase.item.LiquorUseCase;
import domain.usecase.item.MolotovPackUseCase;
import domain.usecase.item.MushroomUseCase;
import domain.usecase.item.NormalSwordUseCase;
import domain.usecase.item.PhoneUseCase;
import domain.usecase.item.PickaxeUseCase;
import domain.usecase.item.RedPotionUseCase;

/** Sells and buys items. Talking to him opens the trade screen. */
public class MerchantUseCase extends TraderUseCase {

    private static final String MERCHANT_SPRITES = "npc/merchant";

    public MerchantUseCase(Surroundings game) {
        super(game, MERCHANT_SPRITES, GameText.MERCHANT_GREETING);
        setItems();
    }

    public void setItems() {
        inventory().add(new RedPotionUseCase(events()));
        inventory().add(new BluePotionUseCase(events()));
        inventory().add(new KeyUseCase(events()));
        inventory().add(new NormalSwordUseCase(events()));
        inventory().add(new AxeUseCase(events()));
        inventory().add(new PickaxeUseCase(events()));
        inventory().add(new ChainsawUseCase(events()));
        inventory().add(new BottlePackUseCase(events()));
        inventory().add(new LiquorUseCase(events()));
        inventory().add(new CigaretteUseCase(events()));
        inventory().add(new AmmoBoxUseCase(events()));
        inventory().add(new FlashlightUseCase(events()));
        inventory().add(new BlueShieldUseCase(events()));
        inventory().add(new PhoneUseCase(events()));
        inventory().add(new MushroomUseCase(events()));
        inventory().add(new BatteryUseCase(events()));
        inventory().add(new BulletproofVestUseCase(events()));
        inventory().add(new BootsUseCase(events()));
        inventory().add(new GrenadePackUseCase(events()));
        inventory().add(new MolotovPackUseCase(events()));
    }
}
