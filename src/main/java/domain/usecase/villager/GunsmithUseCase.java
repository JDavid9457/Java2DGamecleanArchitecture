package domain.usecase.villager;

import java.util.List;

import domain.model.geometry.Direction;
import domain.model.item.Rounds;
import domain.model.text.GameText;
import domain.model.trade.TradeOption;
import domain.usecase.entity.TraderUseCase;
import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.item.AmmoBoxUseCase;
import domain.usecase.item.BatteryUseCase;
import domain.usecase.item.LaserGunUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.item.RoundsBoxUseCase;
import domain.usecase.item.ShotgunUseCase;
import domain.usecase.item.SilencerUseCase;
import domain.usecase.item.WeaponKitUseCase;

/** Vera, who runs the armory: guns, every kind of bullets, the parts to improve weapons, and she improves them too. */
public class GunsmithUseCase extends TraderUseCase {

    private static final String SPRITES = "npc/vera";

    public GunsmithUseCase(Surroundings game) {
        super(game, SPRITES, GameText.VERA_GREETING);
        name = GameText.VERA;
        inventory().add(new ShotgunUseCase(events()));
        inventory().add(new PistolUseCase(events()));
        inventory().add(new MachineGunUseCase(events()));
        inventory().add(new LaserGunUseCase(events()));
        inventory().add(new WeaponKitUseCase(events()));
        inventory().add(new SilencerUseCase(events()));
        inventory().add(new AmmoBoxUseCase(events()));
        for (Rounds rounds : Rounds.values()) {
            inventory().add(new RoundsBoxUseCase(events(), rounds));
        }
        inventory().add(new BatteryUseCase(events()));
    }

    /** She does not leave the counter. */
    @Override
    public void setAction() {
        standStill = true;
        face(Direction.DOWN);
    }

    @Override
    public List<TradeOption> options() {
        return List.of(TradeOption.BUY, TradeOption.SELL, TradeOption.IMPROVE, TradeOption.LEAVE);
    }
}
