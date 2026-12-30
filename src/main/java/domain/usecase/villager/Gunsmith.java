package domain.usecase.villager;

import domain.usecase.entity.Surroundings;
import domain.usecase.entity.Trader;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.Battery;
import domain.usecase.item.LaserGun;
import domain.usecase.item.MachineGun;
import domain.usecase.item.Pistol;
import domain.usecase.item.Rounds;
import domain.usecase.item.RoundsBox;
import domain.usecase.item.Shotgun;
import domain.usecase.item.Silencer;
import domain.usecase.item.WeaponKit;
import domain.usecase.text.GameText;

/** Vera, who shares the workshop with Bruno: guns, every kind of bullets, and the parts to improve weapons. */
public class Gunsmith extends Trader {

    private static final String SPRITES = "npc/vera";

    public Gunsmith(Surroundings game) {
        super(game, SPRITES, GameText.VERA_GREETING);
        name = GameText.VERA;
        inventory().add(new Shotgun(events()));
        inventory().add(new Pistol(events()));
        inventory().add(new MachineGun(events()));
        inventory().add(new LaserGun(events()));
        inventory().add(new WeaponKit(events()));
        inventory().add(new Silencer(events()));
        inventory().add(new AmmoBox(events()));
        for (Rounds rounds : Rounds.values()) {
            inventory().add(new RoundsBox(events(), rounds));
        }
        inventory().add(new Battery(events()));
    }
}
