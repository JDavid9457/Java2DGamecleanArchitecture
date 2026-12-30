package domain.usecase.monster;

import java.util.Objects;
import java.util.function.Function;
import java.util.random.RandomGenerator;

import domain.usecase.monster.gateway.DeathStyle;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.SeveredPartUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.object.WorldObjectUseCase;
import domain.usecase.world.WorldUseCase;

/**
 * It falls to the ground and its gun flies out of its hands; now and then its
 * finger is still on the trigger and a last burst goes up in the air (it hurts
 * nobody). It lies there for a while, blinks and disappears; the gun stays
 * where it lands, for whoever wants it.
 */
public class FallingDeathUseCase implements DeathStyle {

    private static final int LAST_BURST_ONE_IN = 3;
    private static final int LAST_SHOTS = 3;
    private static final int SHOT_FRAMES = 8;
    private static final ParticleStyle FLASHES = new ParticleStyle(0xFFD25A, 4, 3, 10);

    private final DeathStyle lying;
    private final Function<GameEvents, GunUseCase> maker;
    private final RandomGenerator random;
    private boolean lastBurst;
    private GunUseCase gunUseCase;
    private SeveredPartUseCase flying;

    /**
     * @param fallen how it looks on the ground, not null
     * @param maker  makes the gun that flies off, not null
     * @param random decides whether there is a last burst, not null
     */
    public FallingDeathUseCase(Sprite fallen, Function<GameEvents, GunUseCase> maker, RandomGenerator random) {
        this.lying = new LyingDeathUseCase(fallen);
        this.maker = Objects.requireNonNull(maker, "maker");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public boolean advance(MonsterUseCase dying, int frame) {
        if (frame == 1) {
            loseGun(dying);
        } else if (frame == SeveredPartUseCase.FLIGHT_FRAMES + 1) {
            landGun(dying);
        }
        if (lastBurst && frame % SHOT_FRAMES == 0 && frame <= LAST_SHOTS * SHOT_FRAMES) {
            dying.surroundings().events().playSound(SoundId.GUNSHOT);
            dying.burst(FLASHES);
        }
        return lying.advance(dying, frame);
    }

    private void loseGun(MonsterUseCase dying) {
        lastBurst = random.nextInt(LAST_BURST_ONE_IN) == 0;
        dying.lowerWeapon();
        gunUseCase = maker.apply(dying.surroundings().events());
        gunUseCase.loseHold();
        flying = new SeveredPartUseCase(dying.surroundings(), dying, gunUseCase.image(), dying.direction().opposite());
        dying.surroundings().world().particles.add(flying);
    }

    // Where nobody could take it (a wall, the water), it stays by its owner
    private void landGun(MonsterUseCase dying) {
        flying.vanish();
        GridPoint place = dying.senses().tileOf(flying);
        WorldUseCase worldUseCase = dying.surroundings().world();
        boolean outOfReach = dying.surroundings().tileMap().isSolid(worldUseCase.currentMap(), place.col(), place
                .row());
        WorldObjectUseCase where = outOfReach ? dying : flying;
        gunUseCase.moveTo(where.worldX(), where.worldY());
        worldUseCase.addObject(worldUseCase.currentMap(), gunUseCase);
    }

    @Override
    public boolean hides(int frame) {
        return lying.hides(frame);
    }
}
