package infrastructure.drivenadapters.ui;

import domain.model.game.Ammo;
import domain.model.game.Sprite;

/** The picture of each thing carried in the pouch, for the screens that count them. */
final class AmmoPictures {

    private AmmoPictures() {
    }

    /**
     * @param kind what is carried, not null
     * @return its picture, never null
     */
    static Sprite of(Ammo kind) {
        return Sprite.tile(switch (kind) {
            case STONE -> "projectile/stone";
            case BOTTLE -> "objects/bottle";
            case BULLET -> "objects/bullets";
            case BATTERY -> "objects/battery";
            case GRENADE -> "projectile/grenade_1";
            case MOLOTOV -> "projectile/molotov_1";
            case SHELL -> "objects/shells";
            case HOLLOW_POINT -> "objects/rounds_hollow";
            case INCENDIARY -> "objects/rounds_fire";
            case EXPLOSIVE -> "objects/rounds_blast";
            case SHOCK -> "objects/rounds_shock";
        });
    }
}
