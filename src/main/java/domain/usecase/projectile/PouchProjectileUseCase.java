package domain.usecase.projectile;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Ammo;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.ProjectileUseCase;

/** Something the player carries in the pouch and throws: each throw takes one. */
abstract class PouchProjectileUseCase extends ProjectileUseCase {

    private static final int COST = 1;

    private final Ammo kind;

    /**
     * @param game the place, not null
     * @param kind what is taken from the pouch, not null
     */
    protected PouchProjectileUseCase(Surroundings game, Ammo kind) {
        super(game);
        this.kind = Objects.requireNonNull(kind, "kind");
        useCost = COST;
        alive = false;
    }

    @Override
    public boolean haveResource(EntityUseCase user) {
        return user instanceof PlayerUseCase playerUseCase && playerUseCase.pouch().count(kind) >= useCost;
    }

    @Override
    public void subtractResource(EntityUseCase user) {
        if (user instanceof PlayerUseCase playerUseCase) {
            playerUseCase.pouch().use(kind, useCost);
        }
    }
}
