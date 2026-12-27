package domain.usecase.projectile;

import java.util.Objects;

import domain.model.game.Ammo;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.entity.Projectile;
import domain.usecase.entity.Surroundings;

/** Something the player carries in the pouch and throws: each throw takes one. */
abstract class PouchProjectile extends Projectile {

    private static final int COST = 1;

    private final Ammo kind;

    /**
     * @param game the place, not null
     * @param kind what is taken from the pouch, not null
     */
    protected PouchProjectile(Surroundings game, Ammo kind) {
        super(game);
        this.kind = Objects.requireNonNull(kind, "kind");
        useCost = COST;
        alive = false;
    }

    @Override
    public boolean haveResource(Entity user) {
        return user instanceof Player player && player.pouch().count(kind) >= useCost;
    }

    @Override
    public void subtractResource(Entity user) {
        if (user instanceof Player player) {
            player.pouch().use(kind, useCost);
        }
    }
}
